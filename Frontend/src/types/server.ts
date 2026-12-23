import {
    AUTH_TYPE,
    SERVER_STATUS,
    SUBSCRIPTION_FORMAT,
} from "@/constant.ts";

export type AuthType = (typeof AUTH_TYPE)[number];
export type StatusServer = (typeof SERVER_STATUS)[number];
export type SubscriptionFormat = (typeof SUBSCRIPTION_FORMAT)[number];

export interface Servers {
    id: number;
    name: string;
    location: string;
    countryEmoji: string | null;
    ip: string;
    status: StatusServer;
    load: number | null;
    usage: number | null;
    maxUsers: number;
    ping: string | null;
    uptime: number | null;
    lastErrorCode: string | null;
    lastError: string | null;
}

export interface ServerPut {
    name: string;
    location: string;
    countryEmoji: string;
    ip: string;
    status: StatusServer;
    maxUsers: number;
    maxTraffic: number;
    login: string;
    password: string;
    sshAuthType: AuthType;
    sshPrivateKeyObjectKey: string;
    xuiLogin: string;
    xuiPassword: string;
    xuiAuthToken: string;
    subscriptionFormat: SubscriptionFormat;
    port: number;
    webBasePath: string;
}

export interface ServerIpPatch {
    ip: string;
}

export interface ServerGet {
    id: number;
    name: string;
    location: string;
    countryEmoji: string;
    ip: string;
    status: StatusServer;
    maxUsers: number;
    maxTraffic: number;
    port: number;
    sshAuthType: AuthType;
    subscriptionFormat: SubscriptionFormat;
    login?: string;
    password?: string;
    sshPrivateKeyObjectKey?: string;
    xuiLogin?: string;
    xuiPassword?: string;
    xuiAuthToken?: string;
    webBasePath?: string;
}

export interface ServersAllGet {
    id: number;
    name: string;
    location: string;
}

export interface ServerMetricsStatus {
    inProgress: boolean;
}
