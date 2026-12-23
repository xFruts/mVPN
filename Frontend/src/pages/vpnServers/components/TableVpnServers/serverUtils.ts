import type {
    SortDirection,
    SortServerData,
    SortServerFields,
} from "@/types/general.ts";

export const getNextSort = (
    currentField: SortServerFields,
    currentDir: SortDirection,
    title: SortServerFields,
): SortServerData => {
    if (currentField !== title) return `${title},asc`;
    if (currentDir === "asc") return `${title},desc`;
    return "id,asc";
};

export const getCountryName = (code: string): string => {
    try {
        const regionNames = new Intl.DisplayNames([navigator.language], {
            type: "region",
        });
        return regionNames.of(code.toUpperCase()) ?? code;
    } catch {
        return code;
    }
};

export const formatMetric = (value: number | null, suffix = ""): string =>
    value === null ? "—" : `${value}${suffix}`;
