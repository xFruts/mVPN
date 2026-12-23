import { Info } from "lucide-react";
import type { ChangeEvent } from "react";
import type {
    FieldErrors,
    UseFormRegister,
    UseFormWatch,
} from "react-hook-form";
import { serverMessages } from "@/locales/messages.ts";
import type { ServerFormData } from "./ChangeSchema.tsx";
import ServerFormField from "./ServerFormField.tsx";
import styles from "./ChangeVpnServers.module.css";

interface ServerFormFieldsProps {
    register: UseFormRegister<ServerFormData>;
    errors: FieldErrors<ServerFormData>;
    watch: UseFormWatch<ServerFormData>;
    selectedFile: File | null;
    onFileChange: (event: ChangeEvent<HTMLInputElement>) => void;
}

export default function ServerFormFields({
    register,
    errors,
    watch,
    selectedFile,
    onFileChange,
}: ServerFormFieldsProps) {
    const errorMessage = (field: keyof ServerFormData) => {
        const error = errors[field];
        return error?.message ? String(error.message) : undefined;
    };
    const isKeyAuth = watch("sshAuthType") === "KEY";

    return (
        <>
            <ServerFormField
                id="name"
                label={serverMessages.formName}
                error={errorMessage("name")}
                fullWidth
            >
                <input
                    id="name"
                    type="text"
                    placeholder="Germany-VPN-01"
                    data-autofocus
                    {...register("name")}
                />
            </ServerFormField>
            <ServerFormField
                id="location"
                label={serverMessages.formLocation}
                error={errorMessage("location")}
            >
                <input
                    id="location"
                    type="text"
                    placeholder="DE"
                    {...register("location")}
                />
            </ServerFormField>
            <ServerFormField
                id="countryEmoji"
                label={serverMessages.formCountryEmoji}
                error={errorMessage("countryEmoji")}
            >
                <input
                    id="countryEmoji"
                    type="text"
                    placeholder="de"
                    {...register("countryEmoji")}
                />
            </ServerFormField>
            <ServerFormField
                id="ip"
                label={serverMessages.formIp}
                error={errorMessage("ip")}
            >
                <input
                    id="ip"
                    type="text"
                    placeholder="192.168.1.10"
                    {...register("ip")}
                />
            </ServerFormField>
            <ServerFormField
                id="port"
                label={serverMessages.formPort}
                error={errorMessage("port")}
            >
                <input
                    id="port"
                    type="number"
                    {...register("port", { valueAsNumber: true })}
                />
            </ServerFormField>
            <ServerFormField
                id="subscriptionFormat"
                label={serverMessages.formSubscriptionFormat}
                error={errorMessage("subscriptionFormat")}
            >
                <select
                    id="subscriptionFormat"
                    {...register("subscriptionFormat")}
                >
                    <option value="VLESS">VLESS</option>
                    <option value="JSON">JSON</option>
                </select>
            </ServerFormField>
            <ServerFormField
                id="sshAuthType"
                label={serverMessages.formSshAuthType}
                error={errorMessage("sshAuthType")}
            >
                <select
                    id="sshAuthType"
                    {...register("sshAuthType")}
                >
                    <option value="PASSWORD">
                        {serverMessages.formPasswordOption}
                    </option>
                    <option value="KEY">
                        {serverMessages.formKeyOption}
                    </option>
                </select>
            </ServerFormField>
            <ServerFormField
                id="login"
                label={serverMessages.formSshLogin}
                error={errorMessage("login")}
            >
                <input
                    id="login"
                    type="text"
                    placeholder="root"
                    {...register("login")}
                />
            </ServerFormField>
            <ServerFormField
                id={isKeyAuth ? "sshKeyFile" : "sshCredentials"}
                label={
                    isKeyAuth
                        ? serverMessages.formSshPrivateKey
                        : serverMessages.formSshPassword
                }
                error={isKeyAuth ? undefined : errorMessage("password")}
                labelAsSpan={isKeyAuth}
            >
                {isKeyAuth ? (
                    <div className={styles.fileInputWrapper}>
                        <input
                            id="sshKeyFile"
                            type="file"
                            className={styles.hiddenInput}
                            onChange={onFileChange}
                            aria-label={serverMessages.formSshPrivateKey}
                        />
                        <label
                            htmlFor="sshKeyFile"
                            className={styles.fileButton}
                        >
                            {serverMessages.formChooseFile}
                        </label>
                        <span className={styles.fileName}>
                            {selectedFile?.name ?? serverMessages.formNoFile}
                        </span>
                    </div>
                ) : (
                    <input
                        id="sshCredentials"
                        type="password"
                        placeholder="*******"
                        autoComplete="new-password"
                        {...register("password")}
                    />
                )}
            </ServerFormField>
            <div className={`${styles.fullWidth} ${styles.panel}`}>
                <div className={styles.panelHeader}>
                    <Info size={16} />
                    <span>{serverMessages.formXuiPanel}</span>
                </div>
                <div className={styles.panelContent}>
                    <ServerFormField
                        id="xuiLogin"
                        label={serverMessages.formXuiLogin}
                        error={errorMessage("xuiLogin")}
                    >
                        <input
                            id="xuiLogin"
                            type="text"
                            placeholder="admin"
                            {...register("xuiLogin")}
                        />
                    </ServerFormField>
                    <ServerFormField
                        id="xuiPassword"
                        label={serverMessages.formXuiPassword}
                        error={errorMessage("xuiPassword")}
                    >
                        <input
                            id="xuiPassword"
                            type="password"
                            placeholder="admin"
                            autoComplete="new-password"
                            {...register("xuiPassword")}
                        />
                    </ServerFormField>
                    <ServerFormField
                        id="xuiAuthToken"
                        label={serverMessages.formXuiAuthToken}
                        error={errorMessage("xuiAuthToken")}
                    >
                        <input
                            id="xuiAuthToken"
                            type="text"
                            placeholder={serverMessages.formTokenPlaceholder}
                            {...register("xuiAuthToken")}
                        />
                    </ServerFormField>
                    <ServerFormField
                        id="webBasePath"
                        label={serverMessages.formWebBasePath}
                        error={errorMessage("webBasePath")}
                    >
                        <input
                            id="webBasePath"
                            type="text"
                            placeholder="Kq8wcGUtqP5"
                            {...register("webBasePath")}
                        />
                    </ServerFormField>
                </div>
            </div>
            <ServerFormField
                id="maxUsers"
                label={serverMessages.formMaxUsers}
                error={errorMessage("maxUsers")}
            >
                <input
                    id="maxUsers"
                    type="number"
                    {...register("maxUsers", { valueAsNumber: true })}
                />
            </ServerFormField>
            <ServerFormField
                id="maxTraffic"
                label={serverMessages.formMaxTraffic}
                error={errorMessage("maxTraffic")}
            >
                <input
                    id="maxTraffic"
                    type="number"
                    {...register("maxTraffic", { valueAsNumber: true })}
                />
            </ServerFormField>
        </>
    );
}
