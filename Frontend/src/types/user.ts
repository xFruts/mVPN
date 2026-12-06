export type UserRole = "ADMIN" | "SPECIAL" | "REGULAR"
export type UserStatus = "ACTIVE" | "EXPIRED" | "CANCELLED"

export interface UsersGet {
    id: number;
    fullName: string;
    role: UserRole;
    tariffName: string | null;
    startDate: string | null;
    subscriptionStatus: UserStatus | null;
    endDate: string | null;
    telegramUsername?: string | null;
}

export interface UserServerResponse {
    id: number;
    fullName: string;
    userTelegramId: number;
    telegramUsername?: string | null;
    role: string;
    subscription: {
        startDate: string;
        endDate: string;
        status: string;
        tariff?: {
            name: string;
        } | null;
    } | null;
}

export interface UserGet {
    fullName: string;
    userTelegramId: number | undefined;
    telegramUsername?: string | null;
    role: UserRole;
    startDate: string | undefined;
    subscriptionEndDate: string | undefined;
    subscriptionStatus: UserStatus | undefined;
    tariffName: string | undefined;
}

export interface UserUpdate {
    fullName: string;
    userTelegramId: number | undefined | null;
    telegramUsername?: string | null;
    role: UserRole;
    subscriptionStatus: UserStatus | undefined | null;
    subscriptionEndDate: string | undefined | null;
}

export interface UserCreate {
    fullName: string;
    userTelegramId: number | undefined | null;
    telegramUsername?: string | null;
    role: UserRole;
}

export interface AllUsers {
    id: number;
    fullName: string;
    role: UserRole;
    subscriptionStatus: UserStatus;
    endDate: string;
    tariffName: string;
    telegramUsername?: string | null;
}

export interface PaymentRecipient {
    id: number;
    fullName: string;
    telegramUsername: string | null;
    telegramLinked: boolean;
}
