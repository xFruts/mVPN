import { z } from "zod";
import {
    AUTH_TYPE,
    SERVER_STATUS,
    SUBSCRIPTION_FORMAT,
} from "@/constant.ts";
import {
    serverIpMessages,
    serverMessages,
} from "@/locales/messages.ts";

const numberField = z.number({ error: serverMessages.formNumber });

export const schema = z.object({
    name: z.string().min(1, serverMessages.formRequired),
    location: z.string().length(2, serverMessages.formLocationLength),
    countryEmoji: z.string(),
    ip: z.ipv4({ message: serverIpMessages.invalid }),
    status: z.enum(SERVER_STATUS),
    maxUsers: numberField.min(0, serverMessages.formPositive),
    maxTraffic: numberField.min(0, serverMessages.formPositive),
    login: z.string().optional(),
    password: z.string().optional(),
    sshAuthType: z.enum(AUTH_TYPE),
    sshPrivateKeyObjectKey: z.string().optional(),
    xuiLogin: z.string(),
    xuiPassword: z.string(),
    xuiAuthToken: z.string().optional(),
    subscriptionFormat: z.enum(SUBSCRIPTION_FORMAT),
    port: numberField
        .min(1, serverMessages.formPortRange)
        .max(65535, serverMessages.formPortRange),
    webBasePath: z.string(),
});

export type ServerFormData = z.infer<typeof schema>;
