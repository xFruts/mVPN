import type { GetPayingData, PageResponse } from "@/types/general.ts";
import apiClient from "@/api";
import type {
    PayingsGet,
    PayingsPost,
    PayingStats,
} from "@/types/paying.ts";

const url = "/payment"
const Verif = "-verifications"

export const PaymentService = {
    async getPaymentVerifications(getData: GetPayingData) {
        const response = await apiClient.get<PageResponse<PayingsGet>>(
            url + Verif,
            {
                params: getData,
            },
        );
        return response.data;
    },

    async createPaymentVerification(data: PayingsPost) {
        await apiClient.post(url + Verif, data);
    },

    async getPaymentVerificationStats() {
        const response = await apiClient.get<PayingStats>(url + Verif + "/stats", {})
        return response.data;
    },

    async approvePaymentVerification(id: number) {
        await apiClient.post(url + Verif + `/${id}/approve`, {});
    },

    async rejectPaymentVerification(id: number) {
        await apiClient.post(url + Verif + `/${id}/reject`, {});
    },
};