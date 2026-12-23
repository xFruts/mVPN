import type { Servers } from "@/types/server.ts";
import { serverStatusMessages } from "@/locales/messages.ts";
import ServerActionsMenu from "./ServerActionsMenu.tsx";
import type { ServerItemActions } from "./ServerActionsMenu.tsx";
import ServerErrorButton from "./ServerErrorButton.tsx";
import ServerFlag from "./ServerFlag.tsx";
import { formatMetric, getCountryName } from "./serverUtils.ts";
import styles from "./TableVpnServers.module.css";

interface ServerRowProps {
    server: Servers;
    actions: ServerItemActions;
}

export default function ServerRow({ server, actions }: ServerRowProps) {
    const statusClass =
        server.status === "ACTIVE"
            ? styles.online
            : server.status === "INACTIVE"
              ? styles.offline
              : styles.maintenance;
    const load = server.load ?? 0;

    return (
        <tr>
            <td>
                <div className={styles.serverName}>
                    <ServerFlag code={server.location} />
                    <div className={styles.info}>
                        <span className={styles.name}>{server.name}</span>
                        <span className={styles.ipLocation}>
                            {server.ip} • {server.location}{" "}
                            {getCountryName(server.location)}
                        </span>
                    </div>
                </div>
            </td>
            <td className={styles.center}>
                <div className={styles.statusLine}>
                    <span className={`${styles.status} ${statusClass}`}>
                        {serverStatusMessages[server.status]}
                    </span>
                    <ServerErrorButton
                        server={server}
                        onClick={actions.onShowError}
                    />
                </div>
            </td>
            <td className={styles.center}>
                <div className={styles.progressContainer}>
                    <span className={styles.progressLabel}>
                        {formatMetric(server.load, "%")}
                    </span>
                    <div className={styles.progressBar}>
                        <div
                            className={`${styles.progressBarFill} ${styles.bar}`}
                            style={{ width: `${load}%` }}
                        />
                    </div>
                </div>
            </td>
            <td>
                <div className={styles.users}>
                    <span className={styles.usage}>
                        {server.usage ?? 0}
                    </span>
                    / {server.maxUsers}
                </div>
            </td>
            <td className={styles.center}>
                <span className={styles.ping}>
                    {server.ping ?? "—"}
                </span>
            </td>
            <td className={styles.center}>
                <div className={styles.uptime}>
                    <span>{formatMetric(server.uptime, "%")}</span>
                </div>
            </td>
            <td className={styles.end}>
                <ServerActionsMenu server={server} {...actions} />
            </td>
        </tr>
    );
}
