import  { PAYING_STATUS } from "@/constant.ts";

export interface PayingsGet {
    id: number;
    userId: number;
    paidUntilDate: string;
    payerFullName: string;
    paidAmount: number;
    status: (typeof PAYING_STATUS)[number];
    userComment: string;
    adminComment: string;
    createdAt: string;
}

export interface PayingsPost {
    paidUntilDate: string;
    userId: number;
    payerFullName: string;
    paidAmount: number;
    currency: string;
    userComment: string;
    adminComment: string;
}

export interface PayingsSettingsGet {
    id: number;
    billingMonth: string;
    expectedAmount: number;
    bankName: string;
    requisites: string;
    createdBy: string;
    createdAt: string;
}

export interface PayingsSettingsPost {
    billingMonth: string;
    expectedAmount: number;
    bankName: string;
    requisites: string;
}

export interface PayingStats {
    pendingCount: number;
    pendingAmount: number;
}

export type PaymentOfferExtensionType = "TARIFF" | "CUSTOM_DATE";

export interface PaymentOfferCreate {
    userIds: number[];
    amount: number;
    bankName: string;
    requisites: string;
    extensionType: PaymentOfferExtensionType;
    paidUntilDate?: string;
}

export interface PaymentOfferCreationResult {
    offersCreated: number;
    messagesSent: number;
    failedUserIds: number[];
}