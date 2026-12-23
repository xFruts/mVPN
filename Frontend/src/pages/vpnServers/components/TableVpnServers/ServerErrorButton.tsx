import { AlertCircle } from "lucide-react";
import type { Servers } from "@/types/server.ts";
import { serverMessages } from "@/locales/messages.ts";
import styles from "./TableVpnServers.module.css";

interface ServerErrorButtonProps {
    server: Servers;
    onClick: (server: Servers) => void;
}

export default function ServerErrorButton({
    server,
    onClick,
}: ServerErrorButtonProps) {
    if (!server.lastErrorCode) return null;

    return (
        <button
            type="button"
            className={styles.errorButton}
            onClick={() => onClick(server)}
            aria-label={serverMessages.errorAction}
            title={serverMessages.errorAction}
        >
            <AlertCircle size={14} />
        </button>
    );
}
