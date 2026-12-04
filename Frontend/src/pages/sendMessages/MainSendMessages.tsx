import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import PaymentDetails from "./component/PaymentDetails.tsx";
import styles from "./MainSendMessages.module.css";
import { useState } from "react";
import { CUSTOM_BANK_VALUE, USER_ROLES } from "@/constant.ts";
import { Check, SendHorizontal } from 'lucide-react';
import TextMessages from "./component/TextMessages.tsx";
import PaymentRecipientSelector from "./component/PaymentRecipientSelector.tsx";
import { schema } from "./component/SchemaSendMessages.tsx";
import { PaymentOfferService } from "@api/services/paymentOfferService.ts";
import { paymentOfferMessages } from "@/locales/messages.ts";

type FormData = z.infer<typeof schema>;

export default function MainSendMessages() {
    const [state, setState] = useState<"text" | "payment">("payment");
    const [target, setTarget] = useState<string>("all");
    const [plan, setPlan] = useState(false);
    const [selectedUserIds, setSelectedUserIds] = useState<number[]>([]);
    const [isSending, setIsSending] = useState(false);
    const [sendResult, setSendResult] = useState("");

    const form = useForm<FormData>({
        resolver: zodResolver(schema),
        defaultValues: {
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
        form.clearErrors();
        setSendResult("");
        if (selectedUserIds.length === 0) {
            setSendResult(paymentOfferMessages.selectRecipientsFirst);
            return;
        }

        if (!/^\d+(\.\d{1,2})?$/.test(data.price.trim()) || Number(data.price) <= 0) {
            form.setError("price", {
                type: "manual",
                message: paymentOfferMessages.invalidAmount,
            });
            return;
        }
        if (!data.phone.trim() || data.phone.trim().length > 500) {
            form.setError("phone", {
                type: "manual",
                message: paymentOfferMessages.invalidRequisites,
            });
            return;
        }
        if (data.extensionType === "CUSTOM_DATE" && !data.paidUntilDate) {
            form.setError("paidUntilDate", {
                type: "manual",
                message: paymentOfferMessages.customDateRequired,
            });
            return;
        }

        const bankName = data.bank === CUSTOM_BANK_VALUE
            ? data.customBank.trim()
            : data.bank.trim();
        if (!bankName || bankName.length > 100) {
            form.setError(data.bank === CUSTOM_BANK_VALUE ? "customBank" : "bank", {
                type: "manual",
                message: paymentOfferMessages.invalidBankName,
            });
            return;
        }

        setIsSending(true);
        try {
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
            setSendResult(paymentOfferMessages.sendFailed);
        } finally {
            setIsSending(false);
        }
    };

    const handleFormSubmit = (event: React.FormEvent<HTMLFormElement>) => {
        if (state !== "payment") {
            event.preventDefault();
            setSendResult(paymentOfferMessages.textNotSupported);
            return;
        }

        void form.handleSubmit(onSubmit)(event);
    };

    const handleTargetChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        setTarget(e.target.value);
    };

    const handlePlanChange = () => {
        setPlan(!plan);
    }


    return (
        <div className={styles.send}>
            <div className={styles.sendHeader}>
                <span className={styles.sendHeaderTitle}>{paymentOfferMessages.title}</span>
                <span className={styles.sendHeaderSubtitle}>{paymentOfferMessages.subtitle}</span>
                <div className={styles.sendChoice}>
                    <div
                        className={`${styles.textMessages} ${state === "text" ? styles.active : ''}`}
                        onClick={() => setState("text")}
                    >
                        <span>{paymentOfferMessages.textTab}</span>
                    </div>
                    <div
                        className={`${styles.paymentDetails} ${state === "payment" ? styles.active : ''}`}
                        onClick={() => setState("payment")}
                    >
                        <span>{paymentOfferMessages.paymentTab}</span>
                    </div>
                </div>
            </div>
            <div>
                <form onSubmit={handleFormSubmit} className={styles.sendContent}>
                    <div className={styles.sendMany} style={{flex: "2"}}>
                        <div className={styles.sendSample}></div>
                        <div className={styles.sendMain}>
                            {state === "text" ? <TextMessages form={form}/> : <PaymentDetails form={form}/>}
                        </div>
                        {state === "payment" ? (
                            <PaymentRecipientSelector
                                selectedUserIds={selectedUserIds}
                                onSelectedUserIdsChange={setSelectedUserIds}
                            />
                        ) : (
                            <div className={styles.sendRecipients}>
                                <span>{paymentOfferMessages.recipients}</span>
                                <div className={styles.Recipients}>
                                    <label>
                                        <input
                                            type="radio"
                                            name="audience"
                                            value="all"
                                            checked={target === "all"}
                                            onChange={handleTargetChange}
                                        />
                                        <span>{paymentOfferMessages.allUsers}</span>
                                    </label>
                                    <label>
                                        <input
                                            type="radio"
                                            name="audience"
                                            value="role"
                                            checked={target === "role"}
                                            onChange={handleTargetChange}
                                        />
                                        <span>{paymentOfferMessages.byRole}</span>
                                    </label>
                                    <label>
                                        <input
                                            type="radio"
                                            name="audience"
                                            value="ids"
                                            checked={target === "ids"}
                                            onChange={handleTargetChange}
                                        />
                                        <span>{paymentOfferMessages.specificUsers}</span>
                                    </label>
                                </div>
                                {target === "role" ? (
                                    <select className={styles.roleRecipients}>
                                        {USER_ROLES.map((role) => (
                                            <option key={role}>{role}</option>
                                        ))}
                                    </select>
                                ) : target === "ids" ? (
                                    <input
                                        className={styles.roleRecipients}
                                        type="text"
                                        placeholder={paymentOfferMessages.enterIds}
                                    />
                                ) : null}
                            </div>
                        )}
                        <div className={styles.sendButton}>
                            {state === "text" && plan ? (
                                <input type="datetime-local" />
                            ) : <div></div>}
                            <div className={styles.sendButtonItem}>
                                {state === "text" && (
                                    <button type="button" onClick={handlePlanChange}>
                                        {plan
                                            ? paymentOfferMessages.cancelSchedule
                                            : paymentOfferMessages.schedule}
                                    </button>
                                )}
                                <button
                                    type="submit"
                                    disabled={isSending}
                                    style={{backgroundColor: "#4880ff", color: "white"}}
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
                        {sendResult && <span className={styles.sendResult}>{sendResult}</span>}
                    </div>
                    <div className={styles.sendMany} style={{flex: "1"}}>
                        <div className={styles.sendViewing}>
                            <span style={{textAlign: "center"}}>
                                {paymentOfferMessages.previewTelegram}
                            </span>
                            <div className={styles.sendViewingMain}>
                                <span>
                                    {paymentOfferMessages.previewTo}: <strong>
                                        {state === "payment"
                                            ? selectedUserIds.length
                                                : target === "all"
                                                ? paymentOfferMessages.allUsers
                                                : target === "role"
                                                    ? paymentOfferMessages.byRole
                                                    : paymentOfferMessages.specificUsers}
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
                                    <div className={styles.sendViewingDate}>
                                        <span></span>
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
