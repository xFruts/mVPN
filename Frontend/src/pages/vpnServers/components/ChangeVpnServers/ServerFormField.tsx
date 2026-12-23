import { cloneElement, isValidElement } from "react";
import type { ReactNode } from "react";
import styles from "./ChangeVpnServers.module.css";

interface ServerFormFieldProps {
    id: string;
    label: string;
    error?: string;
    fullWidth?: boolean;
    labelAsSpan?: boolean;
    children: ReactNode;
}

interface FieldControlProps {
    "aria-invalid"?: boolean;
    "aria-describedby"?: string;
}

export default function ServerFormField({
    id,
    label,
    error,
    fullWidth = false,
    labelAsSpan = false,
    children,
}: ServerFormFieldProps) {
    const isControl =
        isValidElement<FieldControlProps>(children) &&
        ["input", "select", "textarea"].includes(String(children.type));
    const control = isControl
        ? cloneElement(children, {
              "aria-invalid":
                  Boolean(error) || children.props["aria-invalid"],
              "aria-describedby": error
                  ? `${id}-error`
                  : children.props["aria-describedby"],
          })
        : children;

    return (
        <div className={fullWidth ? styles.fullWidth : undefined}>
            {labelAsSpan ? (
                <span className={styles.fieldLabel}>{label}</span>
            ) : (
                <label htmlFor={id}>{label}</label>
            )}
            {control}
            {error && (
                <span
                    id={`${id}-error`}
                    className={styles.fieldError}
                    role="alert"
                >
                    {error}
                </span>
            )}
        </div>
    );
}
