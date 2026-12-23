import { useEffect, useState } from "react";
import type { ChangeEvent } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { X } from "lucide-react";
import { ServerService } from "@api/services/serverService.ts";
import useServersStore from "@store/useServersStore.ts";
import { serverMessages } from "@/locales/messages.ts";
import Modal from "@pages/shared/modal/Modal.tsx";
import { schema } from "./ChangeSchema.tsx";
import type { ServerFormData } from "./ChangeSchema.tsx";
import ServerFormFields from "./ServerFormFields.tsx";
import styles from "./ChangeVpnServers.module.css";

const defaultValues: Partial<ServerFormData> = {
    name: "",
    location: "",
    countryEmoji: "",
    ip: "",
    status: "ACTIVE",
    port: 2053,
    maxUsers: 100,
    maxTraffic: 500,
    sshAuthType: "PASSWORD",
    subscriptionFormat: "VLESS",
    login: "",
    password: "",
    sshPrivateKeyObjectKey: "",
    xuiLogin: "",
    xuiPassword: "",
    xuiAuthToken: "",
    webBasePath: "",
};

const clearEmptyStrings = <T extends object>(obj: T): Partial<T> =>
    Object.fromEntries(
        Object.entries(obj).filter(
            ([, value]) =>
                value !== "" && value !== null && value !== undefined,
        ),
    ) as Partial<T>;

export default function ChangeVpnServers() {
    const { setIsChangeOpen, selectedServerId, fetchServers } = useServersStore();
    const [selectedFile, setSelectedFile] = useState<File | null>(null);
    const [isLoading, setIsLoading] = useState(false);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [loadError, setLoadError] = useState(false);
    const [submitError, setSubmitError] = useState(false);
    const {
        register,
        handleSubmit,
        reset,
        watch,
        formState: { errors },
    } = useForm<ServerFormData>({
        resolver: zodResolver(schema),
        defaultValues,
    });

    useEffect(() => {
        let cancelled = false;
        setSelectedFile(null);
        setLoadError(false);
        setSubmitError(false);

        if (selectedServerId === -1) {
            reset(defaultValues);
            setIsLoading(false);
            return () => {
                cancelled = true;
            };
        }

        setIsLoading(true);
        ServerService.getServerById(selectedServerId)
            .then((data) => {
                if (!cancelled) reset(data);
            })
            .catch(() => {
                if (!cancelled) {
                    setLoadError(true);
                }
            })
            .finally(() => {
                if (!cancelled) setIsLoading(false);
            });

        return () => {
            cancelled = true;
        };
    }, [selectedServerId, reset]);

    const handleClose = () => {
        if (!isLoading && !isSubmitting) setIsChangeOpen(false);
    };

    const handleFileChange = (event: ChangeEvent<HTMLInputElement>) => {
        const file = event.target.files?.[0];
        if (!file) return;
        setSelectedFile(file);
    };

    const onSubmit = async (data: ServerFormData) => {
        setIsSubmitting(true);
        setSubmitError(false);
        try {
            let sshKeyPath = data.sshPrivateKeyObjectKey ?? "";
            if (selectedFile) {
                sshKeyPath = await ServerService.loadSshKey(selectedFile);
            }
            const payload = clearEmptyStrings({
                ...data,
                sshPrivateKeyObjectKey: sshKeyPath,
            });

            if (selectedServerId === -1) {
                await ServerService.createServer(payload);
            } else {
                await ServerService.updateServer(selectedServerId, payload);
            }
            await fetchServers({});
            setIsChangeOpen(false);
        } catch {
            setSubmitError(true);
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <Modal
            titleId="change-server-title"
            onClose={handleClose}
            className={styles.modalContent}
        >
            <div className={styles.header}>
                <h2 id="change-server-title">
                    {selectedServerId === -1
                        ? serverMessages.formNewTitle
                        : `${serverMessages.formEditTitle}: ${watch("name")}`}
                </h2>
                <button
                    type="button"
                    className={styles.closeButton}
                    aria-label={serverMessages.formCancel}
                    onClick={handleClose}
                    disabled={isLoading || isSubmitting}
                >
                    <X className={styles.X} size={24} />
                </button>
            </div>
            {isLoading ? (
                <div className={`${styles.loading} loadingText`}>
                    {serverMessages.formLoading}
                </div>
            ) : loadError ? (
                <div className={styles.formError} role="alert">
                    {serverMessages.formLoadError}
                </div>
            ) : (
                <>
                    <form
                        id="change-server-form"
                        onSubmit={handleSubmit(onSubmit)}
                    >
                        <div className={`${styles.content} scroll`}>
                            <ServerFormFields
                                register={register}
                                errors={errors}
                                watch={watch}
                                selectedFile={selectedFile}
                                onFileChange={handleFileChange}
                            />
                        </div>
                    </form>
                    {submitError && (
                        <div className={styles.formError} role="alert">
                            {serverMessages.formSaveError}
                        </div>
                    )}
                    <div className={styles.footer}>
                        <button
                            type="button"
                            className={styles.cancel}
                            onClick={handleClose}
                            disabled={isSubmitting}
                        >
                            {serverMessages.formCancel}
                        </button>
                        <button
                            type="submit"
                            form="change-server-form"
                            className={styles.add}
                            disabled={isSubmitting}
                        >
                            {isSubmitting
                                ? serverMessages.formSaving
                                : selectedServerId === -1
                                  ? serverMessages.formAdd
                                  : serverMessages.formSave}
                        </button>
                    </div>
                </>
            )}
        </Modal>
    );
}
