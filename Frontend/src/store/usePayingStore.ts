import type { GetPayingData } from "@/types/general.ts";
import type { PayingsGet, PayingStats } from "@/types/paying.ts";
import { create } from "zustand";
import { immer } from "zustand/middleware/immer";
import { createDataFetcher } from "@pages/shared/setParams.ts";
import { PaymentService } from "@api/services/payingService.ts";
import type { ApiErrorType } from "@api/types.ts";

interface PayingsState {
    payings: PayingsGet[];
    totalElements: number;
    totalPages: number;
    filters: GetPayingData;
    fetchPaying: (newParams: Partial<GetPayingData>) => Promise<void>;
    pendingCount: number | null;
    pendingAmount: number | null;
    statsError: boolean;
    fetchStats: () => Promise<PayingStats | null>;
    loadAllData: () => void;
    error: ApiErrorType | null;
    setError: (error: ApiErrorType) => void;
    isLoading: boolean;
    isInitialized: boolean;
    isOpen: boolean;
    setIsOpen: (param: boolean) => void;
    userId: number;
    setUserId: (userId: number) => void;
}

export const usePayingStore = create<PayingsState>()(
    immer((set, get) => ({
        payings: [],
        totalElements: 0,
        totalPages: 0,
        filters: {
            page: 0,
            size: 20,
            sort: "paidAmount,desc",
            status: "PENDING",
        },
        fetchPaying: createDataFetcher(
            PaymentService.getPaymentVerifications,
            get,
            set,
            "payings",
        ),
        pendingCount: null,
        pendingAmount: null,
        statsError: false,
        fetchStats: async () => {
            try {
                const data = await PaymentService.getPaymentVerificationStats();
                set({
                    pendingAmount: data.pendingAmount,
                    pendingCount: data.pendingCount,
                    statsError: false,
                });
                return data;
            } catch {
                set({ statsError: true });
                return null;
            }
        },
        loadAllData: async () => {
            set({ isLoading: true });
            await Promise.all([get().fetchPaying({}), get().fetchStats()]).finally(() => set({ isLoading: false, isInitialized: true }));
        },
        error: null,
        setError: (error: ApiErrorType) => {
            set({error: error});
        },
        isLoading: false,
        isInitialized: false,
        isOpen: false,
        setIsOpen: (param) => {
            set({ isOpen: param });
        },
        userId: 0,
        setUserId: (userId) => {
            set({ userId: userId });
        },
    })),
);