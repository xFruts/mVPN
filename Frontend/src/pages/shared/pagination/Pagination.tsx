import { useId } from "react";
import type { BasePaginationParams } from "@/types/general.ts";
import { paginationMessages } from "@/locales/messages.ts";
import { ChevronLeft, ChevronRight } from "lucide-react";
import styles from "./Pagination.module.css";

interface PaginationProps<T extends BasePaginationParams> {
    filters: T;
    fetchData: (newParams: Partial<T>) => void;
    totalElements: number;
    totalPages: number;
    disabled?: boolean;
}

export const Pagination = <T extends BasePaginationParams>({
    filters,
    fetchData,
    totalElements,
    totalPages,
    disabled = false,
}: PaginationProps<T>) => {
    const { page = 0, size = 20 } = filters;
    const start = totalElements === 0 ? 0 : page * size + 1;
    const end = Math.min((page + 1) * size, totalElements);
    const sizeId = useId();

    return (
        <div className={styles.changePage}>
            <div className={styles.size}>
                <label htmlFor={sizeId}>
                    {paginationMessages.perPage}
                </label>
                <select
                    id={sizeId}
                    value={filters.size}
                    disabled={disabled}
                    aria-label={paginationMessages.perPage}
                    onChange={(event) => {
                        fetchData({
                            size: Number(event.target.value),
                        } as Partial<T>);
                    }}
                >
                    <option value={10}>10</option>
                    <option value={20}>20</option>
                    <option value={50}>50</option>
                    <option value={100}>100</option>
                </select>
                <span>
                    ({start} - {end} {paginationMessages.of} {totalElements})
                </span>
            </div>
            <div className={styles.page}>
                <button
                    type="button"
                    className={`${styles.chevron} ${disabled || page === 0 ? styles.disable : ""}`}
                    disabled={disabled || page === 0}
                    aria-label={paginationMessages.previous}
                    title={paginationMessages.previous}
                    onClick={() => fetchData({ page: page - 1 } as Partial<T>)}
                >
                    <ChevronLeft size={16} />
                </button>
                <div className={styles.viewPage}>
                    {page + 1} / {totalPages}
                </div>
                <button
                    type="button"
                    className={`${styles.chevron} ${disabled || page + 1 >= totalPages ? styles.disable : ""}`}
                    disabled={disabled || page + 1 >= totalPages}
                    aria-label={paginationMessages.next}
                    title={paginationMessages.next}
                    onClick={() => fetchData({ page: page + 1 } as Partial<T>)}
                >
                    <ChevronRight size={16} />
                </button>
            </div>
        </div>
    );
};
