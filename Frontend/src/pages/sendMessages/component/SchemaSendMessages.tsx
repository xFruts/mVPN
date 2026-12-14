import { z } from "zod";
import { CUSTOM_BANK_VALUE } from "@/constant.ts";
import { paymentOfferMessages } from "@/locales/messages.ts";

const MAX_MESSAGE_LENGTH = 1000;
const MAX_REQUISITES_LENGTH = 500;
const MAX_BANK_NAME_LENGTH = 100;
const AMOUNT_PATTERN = /^\d+(\.\d{1,2})?$/;

export const schema = z.object({
    messageType: z.enum(["text", "payment"]),
    message: z.string().max(MAX_MESSAGE_LENGTH, paymentOfferMessages.messageTooLong),
    price: z.string(),
    phone: z.string(),
    bank: z.string(),
    customBank: z.string(),
    extensionType: z.enum(["TARIFF", "CUSTOM_DATE"]),
    paidUntilDate: z.string(),
}).superRefine((data, context) => {
    if (data.messageType === "text") {
        if (!data.message.trim()) {
            context.addIssue({
                code: "custom",
                path: ["message"],
                message: paymentOfferMessages.messageRequired,
            });
        }
        return;
    }

    const amount = data.price.trim();
    if (!AMOUNT_PATTERN.test(amount) || Number(amount) <= 0) {
        context.addIssue({
            code: "custom",
            path: ["price"],
            message: paymentOfferMessages.invalidAmount,
        });
    }

    const requisites = data.phone.trim();
    if (requisites.length === 0
        || requisites.length > MAX_REQUISITES_LENGTH
        || !/\d/.test(requisites)) {
        context.addIssue({
            code: "custom",
            path: ["phone"],
            message: paymentOfferMessages.invalidRequisites,
        });
    }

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