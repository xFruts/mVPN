import { z } from "zod";
import { paymentOfferMessages } from "@/locales/messages.ts";

export const schema = z.object({
    message: z.string().max(1000),
    price: z.string(),
    phone: z.string(),
    bank: z.string().min(1, paymentOfferMessages.selectBank),
    customBank: z.string().max(100, paymentOfferMessages.invalidBankName),
    extensionType: z.enum(["TARIFF", "CUSTOM_DATE"]),
    paidUntilDate: z.string(),
});