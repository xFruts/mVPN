import { useState } from "react";
import { Pagination } from "@pages/shared/pagination/Pagination.tsx";
import ChangeServerIp from "@pages/vpnServers/components/ChangeServerIp/ChangeServerIp.tsx";
import ServerErrorModal from "@pages/vpnServers/components/ServerErrorModal/ServerErrorModal.tsx";
import { ServerService } from "@api/services/serverService.ts";
import useServersStore from "@store/useServersStore.ts";
import type {
    GetServerData,
    SortDirection,
    SortServerFields,
} from "@/types/general.ts";
import type { Servers } from "@/types/server.ts";
import { serverMessages } from "@/locales/messages.ts";
import ServerCard from "./ServerCard.tsx";
import ServerRow from "./ServerRow.tsx";
import ServerTableHeader from "./ServerTableHeader.tsx";
import type { ServerItemActions } from "./ServerActionsMenu.tsx";
import { getNextSort } from "./serverUtils.ts";
import styles from "./TableVpnServers.module.css";

interface ServerIpEdit {
    id: number;
    ip: string;
}

interface TableVpnServersProps {
    interactionDisabled?: boolean;
}

export default function TableVpnServers({
    interactionDisabled = false,
}: TableVpnServersProps) {
    const [serverForIpEdit, setServerForIpEdit] =
        useState<ServerIpEdit | null>(null);
    const [serverErrorId, setServerErrorId] = useState<number | null>(null);
    const [actionError, setActionError] = useState(false);
    const {
        servers,
        filters,
        totalPages,
        totalElements,
        error,
        fetchServers,
        setIsChangeOpen,
        setSelectedServerId,
    } = useServersStore();
    const [currentField, currentDir] = (filters.sort || "id,asc").split(
        ",",
    ) as [SortServerFields, SortDirection];
    const serverForError =
        servers.find((server) => server.id === serverErrorId) ?? null;

    const handleSort = (field: SortServerFields) => {
        void fetchServers({
            sort: getNextSort(currentField, currentDir, field),
        });
    };

    const handleDelete = async (server: Servers) => {
        setActionError(false);
        try {
            await ServerService.deleteServer(server.id);
            await fetchServers({});
        } catch {
            setActionError(true);
        }
    };

    const actions: ServerItemActions = {
        onEditIp: (server) =>
            setServerForIpEdit({ id: server.id, ip: server.ip }),
        onEdit: (server) => {
            setSelectedServerId(server.id);
            setIsChangeOpen(true);
        },
        onDelete: (server) => void handleDelete(server),
        onShowError: (server) => setServerErrorId(server.id),
    };

    return (
        <div className={styles.vpnserversTable}>
            <table className={`${styles.tableServers} PC`}>
                {totalElements > 0 && (
                    <ServerTableHeader
                        currentField={currentField}
                        currentDir={currentDir}
                        onSort={handleSort}
                        disabled={interactionDisabled}
                    />
                )}
                <tbody>
                    {servers.map((server) => (
                        <ServerRow
                            key={server.id}
                            server={server}
                            actions={actions}
                        />
                    ))}
                </tbody>
            </table>
            <div className={`${styles.listServers} Mobile`}>
                {servers.map((server) => (
                    <ServerCard
                        key={server.id}
                        server={server}
                        actions={actions}
                    />
                ))}
            </div>
            {actionError && (
                <div className={styles.actionError} role="alert">
                    {serverMessages.deleteError}
                </div>
            )}
            {totalPages > 0 && (
                <Pagination
                    filters={filters as GetServerData}
                    fetchData={fetchServers}
                    totalPages={totalPages}
                    totalElements={totalElements}
                    disabled={interactionDisabled}
                />
            )}
            {totalElements === 0 && (
                <div className={styles.trMessage}>
                    <div className={styles.tableMessage}>
                        {error ? (
                            <span className={styles.error} role="alert">
                                {serverMessages.loadError} ({error.statusCode}):
                                {" "}
                                {error.message}
                            </span>
                        ) : (
                            <span>{serverMessages.notFound}</span>
                        )}
                    </div>
                </div>
            )}
            {serverForIpEdit && (
                <ChangeServerIp
                    serverId={serverForIpEdit.id}
                    currentIp={serverForIpEdit.ip}
                    onClose={() => setServerForIpEdit(null)}
                />
            )}
            {serverForError && (
                <ServerErrorModal
                    server={serverForError}
                    onClose={() => setServerErrorId(null)}
                />
            )}
        </div>
    );
}
