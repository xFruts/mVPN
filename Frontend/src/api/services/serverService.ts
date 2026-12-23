import apiClient from "../index";
import type {
    Servers,
    ServerGet,
    ServerIpPatch,
    ServerPut,
    ServersAllGet,
    ServerMetricsStatus,
    StatusServer,
} from "@/types/server.ts";
import type {
    GetServerData,
    PageResponse,
} from "@/types/general.ts";

const url: string = "/servers";

export const ServerService = {
    async getServers(
        getData: Partial<GetServerData>,
    ): Promise<PageResponse<Servers>> {
        const response = await apiClient.get<PageResponse<Servers>>(url, {
            params: getData,
        });
        return response.data;
    },

    async getServerById(id: number): Promise<ServerGet> {
        const response = await apiClient.get<ServerGet>(url + `/${id}`);
        return response.data;
    },

    async getAllServers(): Promise<ServersAllGet[]> {
        const response = await apiClient.get<ServersAllGet[]>(
            url + "/name-and-location",
        );
        return response.data;
    },

    async createServer(serverData: Partial<ServerPut>): Promise<Servers> {
        const response = await apiClient.post<Servers>(url, serverData);
        return response.data;
    },

    async updateServer(
        id: number,
        serverData: Partial<ServerPut>,
    ): Promise<Servers> {
        const response = await apiClient.put<Servers>(
            url + `/${id}`,
            serverData,
        );
        return response.data;
    },

    async deleteServer(id: number): Promise<void> {
        await apiClient.delete<void>(url + `/${id}`);
    },

    async updateStatusServer(
        id: number,
        status: StatusServer,
    ): Promise<void> {
        await apiClient.patch<void>(url + `/${id}/status`, undefined, {
            params: { status },
        });
    },

    async refreshServerMetrics(signal?: AbortSignal): Promise<void> {
        await apiClient.post<void>(url + "/refresh-metrics", undefined, {
            signal,
        });
    },

    async getServerMetricsStatus(
        signal?: AbortSignal,
    ): Promise<ServerMetricsStatus> {
        const response = await apiClient.get<ServerMetricsStatus>(
            url + "/metrics-status",
            { signal },
        );
        return response.data;
    },

    async updateServerIp(id: number, ip: string): Promise<void> {
        const request: ServerIpPatch = { ip };
        await apiClient.patch<void>(url + `/${id}/ip`, request);
    },

    async loadSshKey(file: File): Promise<string> {
        const formData = new FormData();
        formData.append("file", file);

        const response = await apiClient.post<{ objectKey: string }>(
            url + "/ssh-keys",
            formData,
            {
                headers: {
                    "Content-Type": "multipart/form-data",
                },
            },
        );

        return response.data.objectKey;
    },
};
