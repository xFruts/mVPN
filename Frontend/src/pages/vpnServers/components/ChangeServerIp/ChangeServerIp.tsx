import { useState } from "react";
import { X } from "lucide-react";
import { z } from "zod";
import { ServerService } from "@api/services/serverService.ts";
import useServersStore from "@store/useServersStore.ts";
import { serverIpMessages } from "@/locales/messages.ts";
import Modal from "@pages/shared/modal/Modal.tsx";
import styles from "./ChangeServerIp.module.css";

interface ChangeServerIpProps {
    serverId: number;
    currentIp: string;
    onClose: () => void;
}

export default function ChangeServerIp({
    serverId,
    currentIp,
    onClose,
}: ChangeServerIpProps) {
    const [ip, setIp] = useState(currentIp);
    const [error, setError] = useState("");
    const [isSaving, setIsSaving] = useState(false);
    const fetchServers = useServersStore((state) => state.fetchServers);

    const handleClose = () => {
        if (!isSaving) onClose();
    };

    const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
        event.preventDefault();
        const parsedIp = z.ipv4().safeParse(ip.trim());

        if (!parsedIp.success) {
            setError(serverIpMessages.invalid);
            return;
        }

        setError("");
        setIsSaving(true);
        try {
            await ServerService.updateServerIp(serverId, parsedIp.data);
            await fetchServers({});
            onClose();
        } catch {
            setError(serverIpMessages.updateFailed);
        } finally {
            setIsSaving(false);
        }
    };

    return (
        <Modal
            titleId="change-server-ip-title"
            describedBy={error ? "server-ip-error" : undefined}
            onClose={handleClose}
            className={styles.modal}
        >
            <header className={styles.header}>
                <h2 id="change-server-ip-title">
                    {serverIpMessages.title}
                </h2>
                <button
                    className={styles.close}
                    type="button"
                    aria-label={serverIpMessages.close}
                    onClick={handleClose}
                    disabled={isSaving}
                >
                    <X size={20} />
                </button>
            </header>
            <form className={styles.form} onSubmit={handleSubmit}>
                <label htmlFor="server-ip">{serverIpMessages.label}</label>
                <input
                    id="server-ip"
                    data-autofocus
                    autoComplete="off"
                    inputMode="decimal"
                    value={ip}
                    onChange={(event) => setIp(event.target.value)}
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? "server-ip-error" : undefined}
                />
                {error && (
                    <span
                        className={styles.error}
                        id="server-ip-error"
                        role="alert"
                    >
                        {error}
                    </span>
                )}
                <div className={styles.actions}>
                    <button
                        className={styles.cancel}
                        type="button"
                        onClick={handleClose}
                        disabled={isSaving}
                    >
                        {serverIpMessages.cancel}
                    </button>
                    <button
                        className={styles.save}
                        type="submit"
                        disabled={isSaving}
                    >
                        {isSaving
                            ? serverIpMessages.saving
                            : serverIpMessages.save}
                    </button>
                </div>
            </form>
        </Modal>
    );
}
