import { useEffect, useState } from "react";
import { UserService } from "@api/services/userService.ts";
import type { PaymentRecipient } from "@/types/user.ts";
import { paymentOfferMessages } from "@/locales/messages.ts";
import styles from "../MainSendMessages.module.css";

interface PaymentRecipientSelectorProps {
    selectedUserIds: number[];
    onSelectedUserIdsChange: (userIds: number[]) => void;
}

export default function PaymentRecipientSelector({
    selectedUserIds,
    onSelectedUserIdsChange,
}: PaymentRecipientSelectorProps) {
    const [recipients, setRecipients] = useState<PaymentRecipient[]>([]);
    const [search, setSearch] = useState("");
    const [isLoading, setIsLoading] = useState(true);
    const [hasLoadFailed, setHasLoadFailed] = useState(false);

    useEffect(() => {
        let isMounted = true;
        UserService.getPaymentRecipients()
            .then((users) => {
                if (isMounted) {
                    setRecipients(users);
                }
            })
            .catch(() => {
                if (isMounted) {
                    setHasLoadFailed(true);
                }
            })
            .finally(() => {
                if (isMounted) {
                    setIsLoading(false);
                }
            });

        return () => {
            isMounted = false;
        };
    }, []);

    const filteredRecipients = recipients.filter((user) => {
        const searchTerm = search.toLowerCase();
        return user.fullName.toLowerCase().includes(searchTerm)
            || (user.telegramUsername ?? "").toLowerCase().includes(searchTerm);
    });

    const toggleRecipient = (userId: number, selected: boolean) => {
        const nextUserIds = selected
            ? [...selectedUserIds, userId]
            : selectedUserIds.filter((selectedId) => selectedId !== userId);
        onSelectedUserIdsChange(nextUserIds);
    };

    return (
        <div className={styles.sendRecipients}>
            <span>{paymentOfferMessages.recipients}</span>
            <input
                className={styles.roleRecipients}
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder={paymentOfferMessages.searchRecipients}
            />
            <div className={styles.recipientToolbar}>
                <span>
                    {paymentOfferMessages.selectedCount}: {selectedUserIds.length}
                </span>
                <button
                    type="button"
                    onClick={() => onSelectedUserIdsChange(
                        recipients
                            .filter((user) => user.telegramLinked)
                            .map((user) => user.id),
                    )}
                >
                    {paymentOfferMessages.selectAll}
                </button>
                <button type="button" onClick={() => onSelectedUserIdsChange([])}>
                    {paymentOfferMessages.clearSelection}
                </button>
            </div>
            <div className={styles.recipientList}>
                {isLoading && <span>{paymentOfferMessages.loadingRecipients}</span>}
                {hasLoadFailed && <span>{paymentOfferMessages.recipientLoadFailed}</span>}
                {!isLoading && !hasLoadFailed && filteredRecipients.map((user) => (
                    <label className={styles.recipientOption} key={user.id}>
                        <input
                            type="checkbox"
                            checked={selectedUserIds.includes(user.id)}
                            disabled={!user.telegramLinked}
                            onChange={(event) => toggleRecipient(user.id, event.target.checked)}
                        />
                        <span>
                            {user.fullName} ({paymentOfferMessages.userId}: {user.id})
                        </span>
                        <span className={styles.telegramStatus}>
                            {user.telegramUsername
                                ? `@${user.telegramUsername}`
                                : user.telegramLinked
                                    ? paymentOfferMessages.telegramLinked
                                    : paymentOfferMessages.telegramMissing}
                        </span>
                    </label>
                ))}
                {!isLoading && !hasLoadFailed && filteredRecipients.length === 0 && (
                    <span>{paymentOfferMessages.noRecipients}</span>
                )}
            </div>
        </div>
    );
}