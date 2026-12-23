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

export const serverMessages = {
    actions: getMessage("server.actions"),
    settings: getMessage("server.settings"),
    delete: getMessage("server.delete"),
    deleteError: getMessage("server.deleteError"),
    notFound: getMessage("server.notFound"),
    loadError: getMessage("server.loadError"),
    loading: getMessage("server.loading"),
    total: getMessage("server.total"),
    add: getMessage("server.add"),
    refreshList: getMessage("server.refreshList"),
    tableName: getMessage("server.table.name"),
    tableStatus: getMessage("server.table.status"),
    tableLoad: getMessage("server.table.load"),
    tableUsers: getMessage("server.table.users"),
    tablePing: getMessage("server.table.ping"),
    tableUptime: getMessage("server.table.uptime"),
    filterSearchLabel: getMessage("server.filter.searchLabel"),
    filterSearchPlaceholder: getMessage("server.filter.searchPlaceholder"),
    filterStatusLabel: getMessage("server.filter.statusLabel"),
    filterAllStatuses: getMessage("server.filter.allStatuses"),
    statusActive: getMessage("server.status.active"),
    statusInactive: getMessage("server.status.inactive"),
    statusMaintenance: getMessage("server.status.maintenance"),
    formNewTitle: getMessage("server.form.newTitle"),
    formEditTitle: getMessage("server.form.editTitle"),
    formLoading: getMessage("server.form.loading"),
    formName: getMessage("server.form.name"),
    formLocation: getMessage("server.form.location"),
    formCountryEmoji: getMessage("server.form.countryEmoji"),
    formIp: getMessage("server.form.ip"),
    formPort: getMessage("server.form.port"),
    formSubscriptionFormat: getMessage("server.form.subscriptionFormat"),
    formSshAuthType: getMessage("server.form.sshAuthType"),
    formSshLogin: getMessage("server.form.sshLogin"),
    formSshPrivateKey: getMessage("server.form.sshPrivateKey"),
    formSshPassword: getMessage("server.form.sshPassword"),
    formXuiPanel: getMessage("server.form.xuiPanel"),
    formXuiLogin: getMessage("server.form.xuiLogin"),
    formXuiPassword: getMessage("server.form.xuiPassword"),
    formXuiAuthToken: getMessage("server.form.xuiAuthToken"),
    formWebBasePath: getMessage("server.form.webBasePath"),
    formMaxUsers: getMessage("server.form.maxUsers"),
    formMaxTraffic: getMessage("server.form.maxTraffic"),
    formChooseFile: getMessage("server.form.chooseFile"),
    formNoFile: getMessage("server.form.noFile"),
    formCancel: getMessage("server.form.cancel"),
    formSave: getMessage("server.form.save"),
    formAdd: getMessage("server.form.add"),
    formPasswordOption: getMessage("server.form.passwordOption"),
    formKeyOption: getMessage("server.form.keyOption"),
    formSaving: getMessage("server.form.saving"),
    formTokenPlaceholder: getMessage("server.form.tokenPlaceholder"),
    formSaveError: getMessage("server.form.saveError"),
    formLoadError: getMessage("server.form.loadError"),
    formLocationLength: getMessage("server.form.locationLength"),
    formRequired: getMessage("server.form.required"),
    formPortRange: getMessage("server.form.portRange"),
    formPositive: getMessage("server.form.positive"),
    formNumber: getMessage("server.form.number"),
    refreshMetrics: getMessage("server.metrics.refresh"),
    refreshMetricsError: getMessage("server.metrics.refreshError"),
    errorAction: getMessage("server.error.action"),
    errorTitle: getMessage("server.error.title"),
    errorReason: getMessage("server.error.reason"),
    errorDetails: getMessage("server.error.details"),
    errorClose: getMessage("server.error.close"),
    errorPingTimeout: getMessage("server.error.pingTimeout"),
    errorSsh: getMessage("server.error.ssh"),
    errorMonitoring: getMessage("server.error.monitoring"),
    errorUnknown: getMessage("server.error.unknown"),
};

export const serverStatusMessages = {
    ACTIVE: serverMessages.statusActive,
    INACTIVE: serverMessages.statusInactive,
    MAINTENANCE: serverMessages.statusMaintenance,
};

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

export const paginationMessages = {
    perPage: getMessage("pagination.perPage"),
    of: getMessage("pagination.of"),
    previous: getMessage("pagination.previous"),
    next: getMessage("pagination.next"),
};

export const paymentOfferMessages = {
    title: getMessage("payment.offer.title"),
    subtitle: getMessage("payment.offer.subtitle"),
    textTab: getMessage("payment.offer.textTab"),
    paymentTab: getMessage("payment.offer.paymentTab"),
    paymentDetails: getMessage("payment.offer.paymentDetails"),
    amount: getMessage("payment.offer.amount"),
    requisites: getMessage("payment.offer.requisites"),
    bank: getMessage("payment.offer.bank"),
    selectBank: getMessage("payment.offer.selectBank"),
    customBank: getMessage("payment.offer.customBank"),
    customBankPlaceholder: getMessage("payment.offer.customBankPlaceholder"),
    invalidBankName: getMessage("payment.offer.invalidBankName"),
    extensionType: getMessage("payment.offer.extensionType"),
    tariffTerm: getMessage("payment.offer.tariffTerm"),
    customTerm: getMessage("payment.offer.customTerm"),
    paidUntilDate: getMessage("payment.offer.paidUntilDate"),
    recipients: getMessage("payment.offer.recipients"),
    searchRecipients: getMessage("payment.offer.searchRecipients"),
    telegramLinked: getMessage("payment.offer.telegramLinked"),
    telegramMissing: getMessage("payment.offer.telegramMissing"),
    noRecipients: getMessage("payment.offer.noRecipients"),
    loadingRecipients: getMessage("payment.offer.loadingRecipients"),
    selectedCount: getMessage("payment.offer.selectedCount"),
    selectAll: getMessage("payment.offer.selectAll"),
    clearSelection: getMessage("payment.offer.clearSelection"),
    preview: getMessage("payment.offer.preview"),
    noRecipientsSelected: getMessage("payment.offer.noRecipientsSelected"),
    send: getMessage("payment.offer.send"),
    sending: getMessage("payment.offer.sending"),
    sent: getMessage("payment.offer.sent"),
    sentPartial: getMessage("payment.offer.sentPartial"),
    sendFailed: getMessage("payment.offer.sendFailed"),
    selectRecipientsFirst: getMessage("payment.offer.selectRecipientsFirst"),
    invalidAmount: getMessage("payment.offer.invalidAmount"),
    messageTooLong: getMessage("payment.offer.messageTooLong"),
    invalidRequisites: getMessage("payment.offer.invalidRequisites"),
    customDateRequired: getMessage("payment.offer.customDateRequired"),
    dateFieldLabel: getMessage("payment.offer.dateFieldLabel"),
    extensionDateHelp: getMessage("payment.offer.extensionDateHelp"),
    paymentDeadlineHelp: getMessage("payment.offer.paymentDeadlineHelp"),
    recipientLoadFailed: getMessage("payment.offer.recipientLoadFailed"),
    messageRequired: getMessage("payment.offer.messageRequired"),
    broadcastReport: getMessage("payment.offer.broadcastReport"),
    broadcastFailed: getMessage("payment.offer.broadcastFailed"),
    unknownUser: getMessage("payment.offer.unknownUser"),
    broadcastFailureReasons: {
        USER_NOT_FOUND: getMessage("payment.offer.broadcastUserNotFound"),
        TELEGRAM_ID_NOT_LINKED: getMessage("payment.offer.broadcastTelegramNotLinked"),
        TELEGRAM_DELIVERY_FAILED: getMessage("payment.offer.broadcastDeliveryFailed"),
        DELIVERY_INTERRUPTED: getMessage("payment.offer.broadcastDeliveryInterrupted"),
    },
    userId: getMessage("payment.offer.userId"),
    sendText: getMessage("payment.offer.sendText"),
    previewTelegram: getMessage("payment.offer.previewTelegram"),
    previewTo: getMessage("payment.offer.previewTo"),
    textPlaceholder: getMessage("payment.offer.textPlaceholder"),
    textTemplates: getMessage("payment.offer.textTemplates"),
    textLabel: getMessage("payment.offer.textLabel"),
    textInputPlaceholder: getMessage("payment.offer.textInputPlaceholder"),
};

export const paymentQueueMessages = {
    enableNotifications: getMessage("payment.queue.enableNotifications"),
    notificationsEnabled: getMessage("payment.queue.notificationsEnabled"),
    notificationsDenied: getMessage("payment.queue.notificationsDenied"),
    notificationsUnsupported: getMessage("payment.queue.notificationsUnsupported"),
    newVerifications: getMessage("payment.queue.newVerifications"),
    openPending: getMessage("payment.queue.openPending"),
    notificationTitle: getMessage("payment.queue.notificationTitle"),
    notificationBody: getMessage("payment.queue.notificationBody"),
    statsError: getMessage("payment.queue.statsError"),
};

export const configMessages = {
    rotate: getMessage("user.config.rotate"),
    rotating: getMessage("user.config.rotating"),
    rotateConfirm: getMessage("user.config.rotateConfirm"),
    rotateSuccessTitle: getMessage("user.config.rotateSuccessTitle"),
    rotateSuccess: getMessage("user.config.rotateSuccess"),
    rotateFailure: getMessage("user.config.rotateFailure"),
    done: getMessage("user.config.done"),
    close: getMessage("user.config.close"),
};