import { useEffect, useId, useRef, useState } from "react";
import type { KeyboardEvent as ReactKeyboardEvent } from "react";
import { EllipsisVertical } from "lucide-react";
import type { Servers } from "@/types/server.ts";
import { serverIpMessages, serverMessages } from "@/locales/messages.ts";
import styles from "./TableVpnServers.module.css";

export interface ServerItemActions {
    onEditIp: (server: Servers) => void;
    onEdit: (server: Servers) => void;
    onDelete: (server: Servers) => void;
    onShowError: (server: Servers) => void;
}

interface ServerActionsMenuProps extends ServerItemActions {
    server: Servers;
}

export default function ServerActionsMenu({
    server,
    onEditIp,
    onEdit,
    onDelete,
    onShowError,
}: ServerActionsMenuProps) {
    const [isOpen, setIsOpen] = useState(false);
    const containerRef = useRef<HTMLDivElement>(null);
    const menuRef = useRef<HTMLDivElement>(null);
    const triggerRef = useRef<HTMLButtonElement>(null);
    const menuId = useId();

    useEffect(() => {
        if (!isOpen) return;

        menuRef.current?.querySelector<HTMLButtonElement>("button")?.focus();
        const handleClickOutside = (event: MouseEvent) => {
            if (
                event.target instanceof Node &&
                !containerRef.current?.contains(event.target)
            ) {
                setIsOpen(false);
            }
        };
        const handleKeyDown = (event: KeyboardEvent) => {
            if (event.key === "Escape") {
                setIsOpen(false);
                triggerRef.current?.focus();
            }
        };

        document.addEventListener("mousedown", handleClickOutside);
        document.addEventListener("keydown", handleKeyDown);
        return () => {
            document.removeEventListener("mousedown", handleClickOutside);
            document.removeEventListener("keydown", handleKeyDown);
        };
    }, [isOpen]);

    const closeAnd = (action: () => void) => {
        setIsOpen(false);
        triggerRef.current?.focus();
        action();
    };

    const handleMenuKeyDown = (event: ReactKeyboardEvent<HTMLDivElement>) => {
        if (event.key !== "ArrowDown" && event.key !== "ArrowUp") return;
        const items = Array.from(
            menuRef.current?.querySelectorAll<HTMLButtonElement>(
                '[role="menuitem"]',
            ) ?? [],
        );
        if (items.length === 0) return;

        event.preventDefault();
        const currentIndex = items.indexOf(
            document.activeElement as HTMLButtonElement,
        );
        const direction = event.key === "ArrowDown" ? 1 : -1;
        const nextIndex =
            currentIndex === -1
                ? direction === 1
                    ? 0
                    : items.length - 1
                : (currentIndex + direction + items.length) % items.length;
        items[nextIndex]?.focus();
    };

    return (
        <div className={styles.actionsMenu} ref={containerRef}>
            <button
                ref={triggerRef}
                type="button"
                className={styles.ellipsisButton}
                aria-label={serverMessages.actions}
                aria-haspopup="menu"
                aria-expanded={isOpen}
                aria-controls={menuId}
                onClick={() => setIsOpen((value) => !value)}
            >
                <EllipsisVertical className={styles.ellipsis} size={16} />
            </button>
            {isOpen && (
                <div
                    ref={menuRef}
                    id={menuId}
                    className={styles.vpnserversModal}
                    role="menu"
                    onKeyDown={handleMenuKeyDown}
                >
                    <button
                        type="button"
                        role="menuitem"
                        className={`${styles.settings} ${styles.menuButton}`}
                        onClick={() => closeAnd(() => onEditIp(server))}
                    >
                        {serverIpMessages.edit}
                    </button>
                    {server.lastErrorCode && (
                        <button
                            type="button"
                            role="menuitem"
                            className={`${styles.settings} ${styles.menuButton}`}
                            onClick={() => closeAnd(() => onShowError(server))}
                        >
                            {serverMessages.errorAction}
                        </button>
                    )}
                    <button
                        type="button"
                        role="menuitem"
                        className={`${styles.settings} ${styles.menuButton}`}
                        onClick={() => closeAnd(() => onEdit(server))}
                    >
                        {serverMessages.settings}
                    </button>
                    <button
                        type="button"
                        role="menuitem"
                        className={`${styles.delete} ${styles.menuButton}`}
                        onClick={() => closeAnd(() => onDelete(server))}
                    >
                        {serverMessages.delete}
                    </button>
                </div>
            )}
        </div>
    );
}
