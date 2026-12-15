import apiClient from "@/api";

interface BroadcastRequest {
    message: string;
    targetAudience: "CUSTOM_LIST";
    customUserIds: number[];
}

export type BroadcastFailureReason =
    | "USER_NOT_FOUND"
    | "TELEGRAM_ID_NOT_LINKED"
    | "TELEGRAM_DELIVERY_FAILED"
    | "DELIVERY_INTERRUPTED";

export interface BroadcastFailure {
    userId: number | null;
    fullName: string | null;
    telegramUsername: string | null;
    telegramId: number | null;
    failureReason: BroadcastFailureReason;
}

export interface BroadcastResponse {
    recipientsCount: number;
    messagesSent: number;
    messagesFailed: number;
    failedRecipients: BroadcastFailure[];
}

export const BroadcastService = {
    async sendBroadcast(request: BroadcastRequest): Promise<BroadcastResponse> {
        const response = await apiClient.post<BroadcastResponse>("/broadcasts", request);
        return response.data;
    },
};