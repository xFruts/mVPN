import type { UseFormReturn } from 'react-hook-form';
import { z } from 'zod';
import styles from '../MainSendMessages.module.css'
import { schema } from './SchemaSendMessages.tsx'
import { COMMON_BANKS, CUSTOM_BANK_VALUE } from "@/constant.ts";
import { paymentOfferMessages } from "@/locales/messages.ts";

type FormData = z.infer<typeof schema>;

interface BasicInfoProps {
    form: UseFormReturn<FormData>;
}

export default function PaymentDetails({ form }: BasicInfoProps) {
    const { register, formState: { errors } } = form;
    return (
        <div className={styles.Payment}>
            <span>{paymentOfferMessages.paymentDetails}</span>
            <div className={styles.PaymentDetails}>
                <div>
                    <span>{paymentOfferMessages.amount}</span>
                    <input
                        type="number"
                        min="0.01"
                        step="0.01"
                        {...register("price")}
                    />
                    {errors.price && (
                        <span className={styles.formError}>
                                            {errors.price.message}
                                        </span>
                    )}
                </div>
                <small>{paymentOfferMessages.paymentDeadlineHelp}</small>
                <div>
                    <span>{paymentOfferMessages.requisites}</span>
                    <input
                        type="text"
                        maxLength={500}
                        {...register("phone")}
                    />
                    {errors.phone && (
                        <span className={styles.formError}>
                                            {errors.phone.message}
                                        </span>
                    )}
                </div>
                <div>
                    <span>{paymentOfferMessages.bank}</span>
                    <select {...register("bank")}>
                        <option value="">{paymentOfferMessages.selectBank}</option>
                        {COMMON_BANKS.map((bank) => (
                            <option key={bank} value={bank}>{bank}</option>
                        ))}
                        <option value={CUSTOM_BANK_VALUE}>
                            {paymentOfferMessages.customBank}
                        </option>
                    </select>
                    {errors.bank && (
                        <span className={styles.formError}>
                                            {errors.bank.message}
                                        </span>
                    )}
                </div>
                {form.watch("bank") === CUSTOM_BANK_VALUE && (
                    <div>
                        <span>{paymentOfferMessages.customBank}</span>
                        <input
                            type="text"
                            maxLength={100}
                            {...register("customBank")}
                            placeholder={paymentOfferMessages.customBankPlaceholder}
                        />
                        {errors.customBank && (
                            <span className={styles.formError}>
                                {errors.customBank.message}
                            </span>
                        )}
                    </div>
                )}
                <div>
                    <span>{paymentOfferMessages.extensionType}</span>
                    <select {...register("extensionType")}>
                        <option value="TARIFF">{paymentOfferMessages.tariffTerm}</option>
                        <option value="CUSTOM_DATE">{paymentOfferMessages.customTerm}</option>
                    </select>
                </div>
                <small>{paymentOfferMessages.extensionDateHelp}</small>
                {form.watch("extensionType") === "CUSTOM_DATE" && (
                    <div>
                        <span>{paymentOfferMessages.dateFieldLabel}</span>
                        <input type="date" {...register("paidUntilDate")} />
                        {errors.paidUntilDate && (
                            <span className={styles.formError}>
                                {errors.paidUntilDate.message}
                            </span>
                        )}
                    </div>
                )}
            </div>
        </div>
    );
}
