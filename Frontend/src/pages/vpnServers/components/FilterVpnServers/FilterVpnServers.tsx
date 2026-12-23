import { useEffect, useState } from "react";
import { Search } from "lucide-react";
import { SERVER_STATUS } from "@/constant.ts";
import useServersStore from "@store/useServersStore.ts";
import {
    serverMessages,
    serverStatusMessages,
} from "@/locales/messages.ts";
import styles from "./FilterVpnServers.module.css";

const searchDebounceMs = 300;

interface FilterVpnServersProps {
    disabled?: boolean;
}

export default function FilterVpnServers({
    disabled = false,
}: FilterVpnServersProps) {
    const { filters, fetchServers } = useServersStore();
    const [search, setSearch] = useState(filters.search ?? "");

    useEffect(() => {
        if (disabled) return;
        const timeout = setTimeout(() => {
            if (search !== (filters.search ?? "")) {
                void fetchServers({ search });
            }
        }, searchDebounceMs);
        return () => clearTimeout(timeout);
    }, [search, filters.search, fetchServers, disabled]);

    return (
        <div className="padding">
            <div className={styles.filterTable} role="search">
                <div className={styles.input}>
                    <Search size={16} className={styles.search} />
                    <label className={styles.srOnly} htmlFor="server-search">
                        {serverMessages.filterSearchLabel}
                    </label>
                    <input
                        id="server-search"
                        type="search"
                        name="search"
                        value={search}
                        disabled={disabled}
                        placeholder={serverMessages.filterSearchPlaceholder}
                        onChange={(event) => setSearch(event.target.value)}
                    />
                </div>
                <div className={styles.text}>
                    <label className={styles.srOnly} htmlFor="server-status">
                        {serverMessages.filterStatusLabel}
                    </label>
                    <select
                        id="server-status"
                        className={styles.filterInput}
                        value={filters.status ?? ""}
                        disabled={disabled}
                        onChange={(event) => {
                            event.target.blur();
                            void fetchServers({ status: event.target.value });
                        }}
                    >
                        <option value="">
                            {serverMessages.filterAllStatuses}
                        </option>
                        {SERVER_STATUS.map((status) => (
                            <option key={status} value={status}>
                                {serverStatusMessages[status]}
                            </option>
                        ))}
                    </select>
                </div>
            </div>
        </div>
    );
}
