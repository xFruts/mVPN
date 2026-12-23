import { useState } from "react";
import { X } from "lucide-react";
import { z } from "zod";
import { ServerService } from "@api/services/serverService.ts";
import useServersStore from "@store/useServersStore.ts";
import { serverIpMessages } from "@/locales/messages.ts";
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
    const currentPage = useServersStore((state) => state.filters.page);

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
            await fetchServers({ page: currentPage });
            if (useServersStore.getState().error) {
                setError(serverIpMessages.refreshFailed);
                return;
            }
            onClose();
        } catch (requestError) {
            console.error(requestError);
            setError(serverIpMessages.updateFailed);
        } finally {
            setIsSaving(false);
        }
    };

    return (
        <div
            className={styles.overlay}
            onMouseDown={(event) => {
                if (!isSaving && event.target === event.currentTarget) {
                    onClose();
                }
            }}
        >
            <section
                className={styles.modal}
                role="dialog"
                aria-modal="true"
                aria-labelledby="change-server-ip-title"
            >
                <header className={styles.header}>
                    <h2 id="change-server-ip-title">
                        {serverIpMessages.title}
                    </h2>
                    <button
                        className={styles.close}
                        type="button"
                        aria-label={serverIpMessages.close}
                        onClick={onClose}
                        disabled={isSaving}
                    >
                        <X size={20} />
                    </button>
                </header>
                <form className={styles.form} onSubmit={handleSubmit}>
                    <label htmlFor="server-ip">{serverIpMessages.label}</label>
                    <input
                        id="server-ip"
                        autoFocus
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
                            onClick={onClose}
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
            </section>
        </div>
    );
}