import styles from "./update.module.css";
import { RefreshCw } from "lucide-react";

interface UpdateProps<T> {
    isLoading: boolean;
    fetchData: (params: Partial<T>) => Promise<void>;
    label?: string;
}

export default function UpdateButton<T>({
    isLoading,
    fetchData,
    label,
}: UpdateProps<T>) {
    const handleRefresh = () => {
        void fetchData({});
    };

    return (
        <button
            type="button"
            className={styles.updateButton}
            onClick={handleRefresh}
            disabled={isLoading}
            aria-label={label}
            title={label}
        >
            <RefreshCw size={16} className={isLoading ? styles.spinning : ""} />
        </button>
    );
}
