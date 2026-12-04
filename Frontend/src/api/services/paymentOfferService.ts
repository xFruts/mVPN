import apiClient from "@/api";
import type { PaymentOfferCreate, PaymentOfferCreationResult } from "@/types/paying.ts";

export const PaymentOfferService = {
    async createPaymentOffer(data: PaymentOfferCreate): Promise<PaymentOfferCreationResult> {
        const response = await apiClient.post<PaymentOfferCreationResult>("/payment-offers", data);
        return response.data;
    },
};