import { useEffect, useRef } from "react";
import type { ReactNode } from "react";
import styles from "./Modal.module.css";

interface ModalProps {
    titleId: string;
    onClose: () => void;
    children: ReactNode;
    className?: string;
    describedBy?: string;
}

const focusableSelector = [
    "a[href]",
    "button:not([disabled])",
    "input:not([disabled])",
    "select:not([disabled])",
    "textarea:not([disabled])",
    '[tabindex]:not([tabindex="-1"])',
].join(",");

const getFocusableElements = (container: HTMLElement): HTMLElement[] =>
    Array.from(
        container.querySelectorAll<HTMLElement>(focusableSelector),
    ).filter((element) => element.getClientRects().length > 0);

export default function Modal({
    titleId,
    onClose,
    children,
    className,
    describedBy,
}: ModalProps) {
    const dialogRef = useRef<HTMLDivElement>(null);
    const onCloseRef = useRef(onClose);

    useEffect(() => {
        onCloseRef.current = onClose;
    }, [onClose]);

    useEffect(() => {
        const dialog = dialogRef.current;
        if (!dialog) return;

        const previouslyFocused =
            document.activeElement instanceof HTMLElement
                ? document.activeElement
                : null;
        const focusableElements = getFocusableElements(dialog);
        const preferredFocus = dialog.querySelector<HTMLElement>(
            "[data-autofocus]",
        );
        const initialTarget =
            preferredFocus ?? focusableElements[0] ?? dialog;
        if (!dialog.contains(document.activeElement)) {
            initialTarget.focus();
        }

        const handleKeyDown = (event: KeyboardEvent) => {
            if (event.key === "Escape") {
                event.preventDefault();
                event.stopPropagation();
                onCloseRef.current();
                return;
            }
            if (event.key !== "Tab") return;

            const elements = getFocusableElements(dialog);
            if (elements.length === 0) {
                event.preventDefault();
                dialog.focus();
                return;
            }

            const first = elements[0];
            const last = elements[elements.length - 1];
            const activeElement = document.activeElement;
            const isOutside =
                !dialog.contains(activeElement) || activeElement === dialog;

            if (event.shiftKey && (activeElement === first || isOutside)) {
                event.preventDefault();
                last.focus();
            } else if (
                !event.shiftKey &&
                (activeElement === last || isOutside)
            ) {
                event.preventDefault();
                first.focus();
            }
        };

        document.addEventListener("keydown", handleKeyDown);
        return () => {
            document.removeEventListener("keydown", handleKeyDown);
            if (previouslyFocused?.isConnected) {
                previouslyFocused.focus();
            }
        };
    }, []);

    return (
        <div
            className={styles.overlay}
            onMouseDown={(event) => {
                if (event.target === event.currentTarget) {
                    onClose();
                }
            }}
        >
            <div
                ref={dialogRef}
                className={[styles.modal, className].filter(Boolean).join(" ")}
                role="dialog"
                aria-modal="true"
                aria-labelledby={titleId}
                aria-describedby={describedBy}
                tabIndex={-1}
            >
                {children}
            </div>
        </div>
    );
}
