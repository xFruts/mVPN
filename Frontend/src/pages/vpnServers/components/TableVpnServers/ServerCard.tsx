import type { Servers } from "@/types/server.ts";
import ServerActionsMenu from "./ServerActionsMenu.tsx";
import type { ServerItemActions } from "./ServerActionsMenu.tsx";
import ServerErrorButton from "./ServerErrorButton.tsx";
import ServerFlag from "./ServerFlag.tsx";
import styles from "./TableVpnServers.module.css";

interface ServerCardProps {
    server: Servers;
    actions: ServerItemActions;
}

export default function ServerCard({ server, actions }: ServerCardProps) {
    return (
        <div className={styles.server}>
            <div className={styles.serverName}>
                <ServerFlag code={server.location} />
                <div className={styles.nameIp}>
                    <span className={styles.name}>{server.name}</span>
                    <span className={styles.ipLocation}>{server.ip}</span>
                </div>
            </div>
            <div className={styles.info}>
                <div className={styles.mobileStatus}>
                    <div
                        className={`${styles.ping} ${styles.mobilePing}`}
                    >
                        <span>{server.ping ?? "—"}</span>
                    </div>
                    <ServerErrorButton
                        server={server}
                        onClick={actions.onShowError}
                    />
                </div>
                <ServerActionsMenu server={server} {...actions} />
            </div>
        </div>
    );
}
