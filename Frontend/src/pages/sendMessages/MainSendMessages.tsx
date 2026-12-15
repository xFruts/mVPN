import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import PaymentDetails from "./component/PaymentDetails.tsx";
import styles from "./MainSendMessages.module.css";
import { useState } from "react";
import { CUSTOM_BANK_VALUE } from "@/constant.ts";
import { Check, SendHorizontal } from "lucide-react";
import TextMessages from "./component/TextMessages.tsx";
import PaymentRecipientSelector from "./component/PaymentRecipientSelector.tsx";
import { schema } from "./component/SchemaSendMessages.tsx";
import { PaymentOfferService } from "@api/services/paymentOfferService.ts";
import {
    BroadcastService,
    type BroadcastFailure,
} from "@api/services/broadcastService.ts";
import { paymentOfferMessages } from "@/locales/messages.ts";

type FormData = z.infer<typeof schema>;

export default function MainSendMessages() {
    const [state, setState] = useState<"text" | "payment">("payment");
    const [selectedUserIds, setSelectedUserIds] = useState<number[]>([]);
    const [isSending, setIsSending] = useState(false);
    const [sendResult, setSendResult] = useState("");
    const [broadcastFailures, setBroadcastFailures] = useState<BroadcastFailure[]>([]);

    const form = useForm<FormData>({
        resolver: zodResolver(schema),
        defaultValues: {
            messageType: "payment",
            message: "",
            price: "",
            phone: "",
            bank: "",
            customBank: "",
            extensionType: "TARIFF",
            paidUntilDate: "",
        },
    });


    const onSubmit = async (data: FormData) => {
        setSendResult("");
        setBroadcastFailures([]);
        if (selectedUserIds.length === 0) {
            setSendResult(paymentOfferMessages.selectRecipientsFirst);
            return;
        }

        setIsSending(true);
        try {
            if (data.messageType === "text") {
                const result = await BroadcastService.sendBroadcast({
                    message: data.message.trim(),
                    targetAudience: "CUSTOM_LIST",
                    customUserIds: selectedUserIds,
                });
                setBroadcastFailures(result.failedRecipients);
                setSelectedUserIds(result.failedRecipients.flatMap((failure) =>
                    failure.userId === null ? [] : [failure.userId],
                ));
                setSendResult(paymentOfferMessages.broadcastReport
                    .replace("{0}", String(result.recipientsCount))
                    .replace("{1}", String(result.messagesSent))
                    .replace("{2}", String(result.messagesFailed)));
                return;
            }

            const bankName = data.bank === CUSTOM_BANK_VALUE
                ? data.customBank.trim()
                : data.bank.trim();
            const result = await PaymentOfferService.createPaymentOffer({
                userIds: selectedUserIds,
                amount: Number(data.price),
                bankName,
                requisites: data.phone.trim(),
                extensionType: data.extensionType,
                paidUntilDate: data.extensionType === "CUSTOM_DATE"
                    ? data.paidUntilDate
                    : undefined,
            });
            const template = result.messagesSent === result.offersCreated
                ? paymentOfferMessages.sent
                : paymentOfferMessages.sentPartial;
            setSelectedUserIds(result.failedUserIds);
            setSendResult(template
                .replace("{0}", String(result.offersCreated))
                .replace("{1}", String(result.messagesSent))
                .replace("{2}", String(result.failedUserIds.length)));
        } catch {
            setSendResult(data.messageType === "text"
                ? paymentOfferMessages.broadcastFailed
                : paymentOfferMessages.sendFailed);
        } finally {
            setIsSending(false);
        }
    };

    const changeState = (nextState: "text" | "payment") => {
        setState(nextState);
        form.setValue("messageType", nextState);
        setSendResult("");
        setBroadcastFailures([]);
    };


    return (
        <div className={styles.send}>
            <div className={styles.sendHeader}>
                <span className={styles.sendHeaderTitle}>{paymentOfferMessages.title}</span>
                <span className={styles.sendHeaderSubtitle}>{paymentOfferMessages.subtitle}</span>
                <div className={styles.sendChoice}>
                    <div
                        className={`${styles.textMessages} ${state === "text" ? styles.active : ''}`}
                        onClick={() => changeState("text")}
                    >
                        <span>{paymentOfferMessages.textTab}</span>
                    </div>
                    <div
                        className={`${styles.paymentDetails} ${state === "payment" ? styles.active : ''}`}
                        onClick={() => changeState("payment")}
                    >
                        <span>{paymentOfferMessages.paymentTab}</span>
                    </div>
                </div>
            </div>
            <div>
                <form onSubmit={form.handleSubmit(onSubmit)} className={styles.sendContent}>
                    <div className={`${styles.sendMany} ${styles.sendFormColumn}`}>
                        <div className={styles.sendSample}></div>
                        <div className={styles.sendMain}>
                            {state === "text" ? <TextMessages form={form}/> : <PaymentDetails form={form}/>}
                        </div>
                        <PaymentRecipientSelector
                            selectedUserIds={selectedUserIds}
                            onSelectedUserIdsChange={setSelectedUserIds}
                        />
                        <div className={styles.sendButton}>
                            <div className={styles.sendButtonItem}>
                                <button
                                    type="submit"
                                    disabled={isSending}
                                    className={styles.submitButton}
                                >
                                    <SendHorizontal />
                                    {isSending
                                        ? paymentOfferMessages.sending
                                        : state === "payment"
                                            ? paymentOfferMessages.send
                                            : paymentOfferMessages.sendText}
                                </button>
                            </div>
                        </div>
                        {sendResult && (
                            <div className={styles.sendResult} role="status" aria-live="polite">
                                <span>{sendResult}</span>
                                {broadcastFailures.length > 0 && (
                                    <ul className={styles.sendFailureList}>
                                        {broadcastFailures.map((failure) => (
                                            <li
                                                key={`${failure.userId ?? "unknown"}-${failure.failureReason}`}
                                            >
                                                <strong>
                                                    {failure.fullName
                                                        ?? `${paymentOfferMessages.unknownUser} (${paymentOfferMessages.userId}: ${failure.userId})`}
                                                </strong>
                                                {failure.telegramUsername
                                                    && ` (@${failure.telegramUsername})`}
                                                {`: ${paymentOfferMessages.broadcastFailureReasons[failure.failureReason]}`}
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                        )}
                    </div>
                    <div className={`${styles.sendMany} ${styles.sendPreviewColumn}`}>
                        <div className={styles.sendViewing}>
                            <span style={{textAlign: "center"}}>
                                {paymentOfferMessages.previewTelegram}
                            </span>
                            <div className={styles.sendViewingMain}>
                                <span>
                                    {paymentOfferMessages.previewTo}: <strong>
                                        {selectedUserIds.length}
                                    </strong>
                                </span>
                                <div className={styles.sendViewingMessage}>
                                    <div className={styles.sendViewingText}>
                                        {state === "payment" ? (
                                            <>
                                                <p>{paymentOfferMessages.paymentDetails}:</p>
                                                <p>{paymentOfferMessages.amount}: {form.watch("price")} ₽</p>
                                                <p>{paymentOfferMessages.bank}: {
                                                    form.watch("bank") === CUSTOM_BANK_VALUE
                                                        ? form.watch("customBank")
                                                        : form.watch("bank")
                                                }</p>
                                                <p>{paymentOfferMessages.requisites}: {form.watch("phone")}</p>
                                                <p>{paymentOfferMessages.paidUntilDate}: {
                                                    form.watch("extensionType") === "CUSTOM_DATE"
                                                        ? form.watch("paidUntilDate")
                                                        : paymentOfferMessages.tariffTerm}
                                                </p>
                                            </>
                                        ) : (
                                            <p>
                                                {form.watch("message")
                                                    || paymentOfferMessages.textPlaceholder}
                                            </p>
                                        )}
                                    </div>
                                    <div
                                        className={styles.sendViewingDate}
                                        aria-hidden="true"
                                    >
                                        <Check size={15}/>
                                        <Check size={15}/>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </form>
            </div>
        </div>
    );
}
