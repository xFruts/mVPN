import apiClient from "@/api";

interface BroadcastRequest {
    message: string;
    targetAudience: "CUSTOM_LIST";
    customUserIds: number[];
}

export const BroadcastService = {
    async sendBroadcast(request: BroadcastRequest): Promise<void> {
        await apiClient.post("/broadcasts", request);
    },
};