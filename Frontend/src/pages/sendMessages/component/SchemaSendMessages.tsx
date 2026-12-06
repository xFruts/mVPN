import { z } from "zod";
import { CUSTOM_BANK_VALUE } from "@/constant.ts";
import { paymentOfferMessages } from "@/locales/messages.ts";

const MAX_MESSAGE_LENGTH = 1000;
const MAX_REQUISITES_LENGTH = 500;
const MAX_BANK_NAME_LENGTH = 100;
const AMOUNT_PATTERN = /^\d+(\.\d{1,2})?$/;

export const schema = z.object({
    message: z.string().max(MAX_MESSAGE_LENGTH, paymentOfferMessages.messageTooLong),
    price: z.string().refine((value) => {
        const amount = value.trim();
        return AMOUNT_PATTERN.test(amount) && Number(amount) > 0;
    }, paymentOfferMessages.invalidAmount),
    phone: z.string().refine((value) => {
        const requisites = value.trim();
        return requisites.length > 0
            && requisites.length <= MAX_REQUISITES_LENGTH
            && /\d/.test(requisites);
    }, paymentOfferMessages.invalidRequisites),
    bank: z.string(),
    customBank: z.string(),
    extensionType: z.enum(["TARIFF", "CUSTOM_DATE"]),
    paidUntilDate: z.string(),
}).superRefine((data, context) => {
    const bankName = data.bank.trim();
    if (data.bank === CUSTOM_BANK_VALUE) {
        const customBankName = data.customBank.trim();
        if (!customBankName || customBankName.length > MAX_BANK_NAME_LENGTH) {
            context.addIssue({
                code: "custom",
                path: ["customBank"],
                message: paymentOfferMessages.invalidBankName,
            });
        }
    } else if (!bankName) {
        context.addIssue({
            code: "custom",
            path: ["bank"],
            message: paymentOfferMessages.selectBank,
        });
    } else if (bankName.length > MAX_BANK_NAME_LENGTH) {
        context.addIssue({
            code: "custom",
            path: ["bank"],
            message: paymentOfferMessages.invalidBankName,
        });
    }

    if (data.extensionType === "CUSTOM_DATE" && !data.paidUntilDate.trim()) {
        context.addIssue({
            code: "custom",
            path: ["paidUntilDate"],
            message: paymentOfferMessages.customDateRequired,
        });
    }
});