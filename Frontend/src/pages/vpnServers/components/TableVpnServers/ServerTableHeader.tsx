import { ChevronDown, ChevronUp, ChevronsUpDown } from "lucide-react";
import type {
    SortDirection,
    SortServerFields,
    TitlesServer,
} from "@/types/general.ts";
import { serverMessages } from "@/locales/messages.ts";
import styles from "./TableVpnServers.module.css";

interface ServerTableHeaderProps {
    currentField: SortServerFields;
    currentDir: SortDirection;
    onSort: (field: SortServerFields) => void;
    disabled?: boolean;
}

const sideClasses: Record<TitlesServer["side"], string> = {
    "flex-start": styles.justifyStart,
    center: styles.justifyCenter,
    "flex-end": styles.justifyEnd,
};

const titles: TitlesServer[] = [
    {
        name: serverMessages.tableName,
        api: "name",
        side: "flex-start",
    },
    {
        name: serverMessages.tableStatus,
        api: "status",
        side: "center",
    },
    {
        name: serverMessages.tableLoad,
        api: "load",
        side: "center",
    },
    {
        name: serverMessages.tableUsers,
        api: "maxUsers",
        side: "center",
    },
    {
        name: serverMessages.tablePing,
        api: "ping",
        side: "center",
    },
    {
        name: serverMessages.tableUptime,
        api: "uptime",
        side: "center",
    },
];

export default function ServerTableHeader({
    currentField,
    currentDir,
    onSort,
    disabled = false,
}: ServerTableHeaderProps) {
    return (
        <thead>
            <tr className={styles.trTitle}>
                {titles.map((title) => {
                    const isActive = currentField === title.api;
                    const ariaSort = isActive
                        ? currentDir === "asc"
                            ? "ascending"
                            : "descending"
                        : "none";
                    return (
                        <th key={title.api} scope="col" aria-sort={ariaSort}>
                            <button
                                type="button"
                                className={`${styles.tableTitle} ${sideClasses[title.side]}`}
                                disabled={disabled}
                                onClick={() => onSort(title.api)}
                            >
                                <span>{title.name}</span>
                                <span className={styles.chevron}>
                                    {isActive && currentDir === "asc" ? (
                                        <ChevronDown size={12} />
                                    ) : isActive && currentDir === "desc" ? (
                                        <ChevronUp size={12} />
                                    ) : (
                                        <ChevronsUpDown size={12} />
                                    )}
                                </span>
                            </button>
                        </th>
                    );
                })}
                <th scope="col" className={styles.end}>
                    <span className="PC">{serverMessages.actions}</span>
                </th>
            </tr>
        </thead>
    );
}
