import { Plus, RefreshCw } from "lucide-react";
import FilterVpnServers from "./components/FilterVpnServers/FilterVpnServers.tsx";
import TableVpnServers from "./components/TableVpnServers/TableVpnServers.tsx";
import styles from "./MainVpnServers.module.css";
import { useEffect, useState } from "react";
import useServersStore from "@store/useServersStore.ts";
import ChangeVpnServers from "@pages/vpnServers/components/ChangeVpnServers/ChangeVpnServers.tsx";
import UpdateButton from "@pages/shared/update/update.tsx";
import type { GetServerData } from "@/types/general.ts";
import { ServerService } from "@api/services/serverService.ts";
import { serverMessages } from "@/locales/messages.ts";

const metricsPollIntervalMs = 1000;

const waitForMetricsRefresh = async () => {
    while ((await ServerService.getServerMetricsStatus()).inProgress) {
        await new Promise<void>((resolve) => {
            setTimeout(resolve, metricsPollIntervalMs);
        });
    }
};

export default function MainVpnServers() {
    const {
        fetchServers,
        setIsChangeOpen,
        isChangeOpen,
        setIsOpen,
        totalElements,
        isLoading,
        isInitialized,
        error,
    } = useServersStore();
    const [isMetricsRefreshing, setIsMetricsRefreshing] = useState(false);
    const [metricsError, setMetricsError] = useState(false);

    const handleMetricsRefresh = async () => {
        setIsMetricsRefreshing(true);
        setMetricsError(false);
        try {
            await ServerService.refreshServerMetrics();
            await waitForMetricsRefresh();
        } catch (error) {
            console.error(error);
            setMetricsError(true);
            setIsMetricsRefreshing(false);
            return;
        }

        try {
            await fetchServers({});
        } finally {
            setIsMetricsRefreshing(false);
        }
    };

    useEffect(() => {
        fetchServers({});
    }, [fetchServers]);

    if (!isInitialized) {
        return <div className={"loadingText"}>Загрузка серверов...</div>;
    }

    if (error && error.statusCode >= 500) {
        return (
            <div className={styles.errorText}>
                Ошибка сервера ({error.statusCode}): {error.message}
            </div>
        );
    }

    return (
        <div className="component">
            <div className={`componentHeader ${styles.padding}`}>
                <span className="componentText">
                    Всего серверов: {totalElements}
                </span>
                <div className={styles.serversButton}>
                    <UpdateButton<GetServerData>
                        isLoading={isLoading || isMetricsRefreshing}
                        fetchData={fetchServers}
                    />
                    <button
                        type="button"
                        className={styles.refreshMetricsButton}
                        onClick={() => void handleMetricsRefresh()}
                        disabled={isLoading || isMetricsRefreshing}
                        aria-label={serverMessages.refreshMetrics}
                        title={serverMessages.refreshMetrics}
                    >
                        <RefreshCw
                            size={16}
                            className={isMetricsRefreshing ? styles.spinning : ""}
                        />
                        <span>{serverMessages.refreshMetrics}</span>
                    </button>
                    <div
                        className={"addButton"}
                        onClick={() => {
                            setIsChangeOpen(true);
                            setIsOpen(-1);
                        }}
                    >
                        <Plus size={16} />
                        <span>
                            Добавить <span className={"PC"}>сервер</span>
                        </span>
                    </div>
                </div>
            </div>
            {metricsError && (
                <div className={styles.errorText}>
                    {serverMessages.refreshMetricsError}
                </div>
            )}
            <FilterVpnServers />
            <TableVpnServers />
            {isChangeOpen && <ChangeVpnServers />}
        </div>
    );
}