import { Plus, RefreshCw } from "lucide-react";
import { useEffect } from "react";
import FilterVpnServers from "./components/FilterVpnServers/FilterVpnServers.tsx";
import TableVpnServers from "./components/TableVpnServers/TableVpnServers.tsx";
import styles from "./MainVpnServers.module.css";
import useServerMetricsRefresh from "./useServerMetricsRefresh.ts";
import useServersStore from "@store/useServersStore.ts";
import ChangeVpnServers from "@pages/vpnServers/components/ChangeVpnServers/ChangeVpnServers.tsx";
import UpdateButton from "@pages/shared/update/update.tsx";
import type { GetServerData } from "@/types/general.ts";
import { serverMessages } from "@/locales/messages.ts";

export default function MainVpnServers() {
    const {
        fetchServers,
        setIsChangeOpen,
        isChangeOpen,
        setSelectedServerId,
        totalElements,
        isLoading,
        isInitialized,
        error,
    } = useServersStore();
    const {
        isRefreshing: isMetricsRefreshing,
        hasError: metricsError,
        refresh: refreshMetrics,
    } = useServerMetricsRefresh();

    useEffect(() => {
        void fetchServers({});
    }, [fetchServers]);

    if (!isInitialized) {
        return <div className="loadingText">{serverMessages.loading}</div>;
    }

    if (error && error.statusCode >= 500) {
        return (
            <div className={styles.errorText} role="alert">
                {serverMessages.loadError} ({error.statusCode}): {error.message}
            </div>
        );
    }

    return (
        <div className="component">
            <div className={`componentHeader ${styles.padding}`}>
                <span className="componentText">
                    {serverMessages.total}: {totalElements}
                </span>
                <div className={styles.serversButton}>
                    <UpdateButton<GetServerData>
                        isLoading={isLoading || isMetricsRefreshing}
                        fetchData={fetchServers}
                        label={serverMessages.refreshList}
                    />
                    <button
                        type="button"
                        className={styles.refreshMetricsButton}
                        onClick={() => void refreshMetrics()}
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
                    <button
                        type="button"
                        className="addButton"
                        onClick={() => {
                            setIsChangeOpen(true);
                            setSelectedServerId(-1);
                        }}
                    >
                        <Plus size={16} />
                        <span>{serverMessages.add}</span>
                    </button>
                </div>
            </div>
            {metricsError && (
                <div className={styles.errorText} role="alert">
                    {serverMessages.refreshMetricsError}
                </div>
            )}
            <FilterVpnServers disabled={isLoading || isMetricsRefreshing} />
            <TableVpnServers
                interactionDisabled={isLoading || isMetricsRefreshing}
            />
            {isChangeOpen && <ChangeVpnServers />}
        </div>
    );
}
