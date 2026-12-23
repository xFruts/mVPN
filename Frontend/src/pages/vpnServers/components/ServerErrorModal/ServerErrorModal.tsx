import { X } from "lucide-react";
import type { Servers } from "@/types/server.ts";
import { serverMessages } from "@/locales/messages.ts";
import Modal from "@pages/shared/modal/Modal.tsx";
import styles from "./ServerErrorModal.module.css";

interface ServerErrorModalProps {
    server: Pick<Servers, "name" | "lastErrorCode" | "lastError">;
    onClose: () => void;
}

const errorTitles: Record<string, string> = {
    PING_TIMEOUT: serverMessages.errorPingTimeout,
    SSH_ERROR: serverMessages.errorSsh,
    MONITORING_ERROR: serverMessages.errorMonitoring,
};

export default function ServerErrorModal({
    server,
    onClose,
}: ServerErrorModalProps) {
    const errorTitle = errorTitles[server.lastErrorCode ?? ""]
        ?? serverMessages.errorUnknown;

    return (
        <Modal
            titleId="server-error-title"
            describedBy="server-error-reason"
            onClose={onClose}
            className={styles.modal}
        >
            <header className={styles.header}>
                <h2 id="server-error-title">
                    {serverMessages.errorTitle}: {server.name}
                </h2>
                <button
                    className={styles.close}
                    type="button"
                    aria-label={serverMessages.errorClose}
                    onClick={onClose}
                    data-autofocus
                >
                    <X size={20} />
                </button>
            </header>
            <div className={styles.content}>
                <span className={styles.label}>
                    {serverMessages.errorReason}
                </span>
                <p className={styles.reason} id="server-error-reason">
                    {errorTitle}
                </p>
                {server.lastError && (
                    <>
                        <span className={styles.label}>
                            {serverMessages.errorDetails}
                        </span>
                        <p className={styles.details}>{server.lastError}</p>
                    </>
                )}
            </div>
            <div className={styles.actions}>
                <button
                    className={styles.closeButton}
                    type="button"
                    onClick={onClose}
                >
                    {serverMessages.errorClose}
                </button>
            </div>
        </Modal>
    );
}
