import defaultMessages from "./messages.properties?raw";
import englishMessages from "./messages_en.properties?raw";

const localeMessages = navigator.language.toLowerCase().startsWith("en")
    ? englishMessages
    : defaultMessages;

function getMessage(key: string): string {
    const line = localeMessages
        .split(/\r?\n/)
        .find((entry) => entry.startsWith(`${key}=`));

    if (!line) {
        throw new Error(`Missing localized message: ${key}`);
    }

    return line.slice(key.length + 1);
}

export const serverIpMessages = {
    edit: getMessage("server.ip.edit"),
    title: getMessage("server.ip.title"),
    close: getMessage("server.ip.close"),
    label: getMessage("server.ip.label"),
    invalid: getMessage("server.ip.invalid"),
    updateFailed: getMessage("server.ip.updateFailed"),
    cancel: getMessage("server.ip.cancel"),
    saving: getMessage("server.ip.saving"),
    save: getMessage("server.ip.save"),
};