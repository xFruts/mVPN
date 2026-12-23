import { useCallback, useEffect, useRef, useState } from "react";
import { ServerService } from "@api/services/serverService.ts";
import useServersStore from "@store/useServersStore.ts";

const pollIntervalMs = 1000;
const maxPollAttempts = 120;

const waitForMetricsRefresh = async (signal: AbortSignal) => {
    for (let attempt = 0; attempt < maxPollAttempts; attempt += 1) {
        if (signal.aborted) return;
        const status = await ServerService.getServerMetricsStatus(signal);
        if (!status.inProgress || signal.aborted) return;
        await new Promise<void>((resolve) => {
            setTimeout(resolve, pollIntervalMs);
        });
    }
    throw new Error("Server metrics refresh timed out");
};

export default function useServerMetricsRefresh() {
    const fetchServers = useServersStore((state) => state.fetchServers);
    const [isRefreshing, setIsRefreshing] = useState(false);
    const [hasError, setHasError] = useState(false);
    const abortRef = useRef<AbortController | null>(null);

    useEffect(() => {
        return () => abortRef.current?.abort();
    }, []);

    const refresh = useCallback(async () => {
        abortRef.current?.abort();
        const controller = new AbortController();
        abortRef.current = controller;
        setIsRefreshing(true);
        setHasError(false);

        try {
            await ServerService.refreshServerMetrics(controller.signal);
            await waitForMetricsRefresh(controller.signal);
            if (controller.signal.aborted) return;
            const currentPage = useServersStore.getState().filters.page;
            await fetchServers({ page: currentPage });
        } catch {
            if (controller.signal.aborted) return;
            setHasError(true);
        } finally {
            if (!controller.signal.aborted) {
                setIsRefreshing(false);
            }
        }
    }, [fetchServers]);

    return { isRefreshing, hasError, refresh };
}
