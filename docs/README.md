# IDUKA Shop Management System

## Project Documentation

**Prepared by:** Kwizera Ngendahayo Josias  
**ID:** 26135  
**Project:** IDUKA - Shop Management System  
**Audience:** Shop owners, reviewers, and project evaluators

Download the formatted [PDF project documentation](IDUKA_Project_Documentation_Kwizera_Ngendahayo_Josias_26135.pdf).

## 1. Project description

IDUKA is a shop management system designed to help a shop owner organize everyday business records in one application. It brings together product and stock information, sales, customer credit, payments, expenses, and a summary of shop activity.

The application is intended for Umucuruzi and other small shop operators, with Rwanda-oriented usage such as Rwandan francs (RWF), English and Kinyarwanda interface options, and shop payment details for Mobile Money, MoMo Pay, and Airtel Money.

IDUKA has a web interface and a server-side application. The owner uses the interface to enter and review activity. The backend validates and processes requests, and PostgreSQL stores the application records.

## 2. Problem statement

Shop activity is often recorded in separate notebooks, calculators, or informal lists. When stock, sales, expenses, customer debts, and payments are kept separately, it can be difficult for an owner to answer basic questions:

- Which products are available, and which may need restocking?
- What was sold, and how much is still owed?
- Which customer has an outstanding balance?
- What payments have been recorded, and by which method?
- What shop expenses should be included when reviewing business activity?

Manual and disconnected record keeping can make it harder to find past transactions, notice low stock, and understand the difference between a sale, money received, and money still owed.

## 3. Project objectives

IDUKA aims to:

1. Keep common shop records together in one owner-facing system.
2. Make product quantities and low-stock situations easier to review.
3. Record sales and show payment status and remaining balances.
4. Help the owner track customer credit, incoming payments, and shop expenses.
5. Present records in a readable interface that supports English and Kinyarwanda.
6. Let the owner manage profile and customer-facing payment details.

## 4. Problem-solving approach

IDUKA addresses the record-keeping problem by connecting daily activities to their relevant screens:

- **Product and stock records:** An owner creates a product entry, enters prices and quantity, and checks its stock status in Inventory.
- **Sales records:** The owner records the products and quantities sold. The Sales screen shows the customer, total, payment status, and outstanding balance.
- **Payments:** Amounts received are recorded with their method, date, and related sale or balance. The Payments screen provides a history of recorded receipts.
- **Customer credit:** An unpaid amount can be tracked against the customer so later repayments can be recorded and the remaining balance reviewed.
- **Expenses:** Shop costs can be recorded separately from sales and payments, helping the owner review different types of activity.
- **Overview:** The owner can return to a summary and follow links to records that need attention, such as low stock or an outstanding balance.

The system improves organization and visibility; it does not replace the owner's responsibility to verify money received, review records, and make business decisions.

## 5. Main system areas

### Overview

Shows a summarized view of shop activity and attention items. The owner can use it as a starting point and open the relevant screen to inspect records.

### Inventory

Displays products, categories, current stock, unit cost, and selling price. The owner can add products, use stock actions, and review stock information. A low-stock indicator helps identify products that may need attention.

![Inventory screen showing products, quantities, prices, and a low-stock notice](screenshots/inventory-low-stock.png)

### Sales

Records sales and makes the sale total, customer, payment status, and balance visible. A sale that has not been fully paid remains distinguishable from a paid sale.

![Sales screen showing customers, sale totals, payment status, and balances](screenshots/sales-payment-status.png)

### Customer credit

Provides a place to review customer balances and related payment activity. When a customer repays an amount, the owner records it against the appropriate balance.

### Expenses

Records shop operating expenses. Reviewing these separately from incoming payments helps the owner understand the different kinds of shop activity.

### Payments

Lists money recorded as received, with information such as related sale, method, date, and amount. The examples below show the Payments screen in two supplied captures.

![Payments screen showing recorded receipts and methods](screenshots/payments-overview.png)

![Second supplied capture of the Payments screen](screenshots/payments-history.png)

### Owner profile and settings

The settings menu provides language, appearance, and brightness preferences. The owner profile can include a profile photo and customer-facing Mobile Money, MoMo Pay, or Airtel Money details. A profile photo can be PNG, JPEG, or WebP up to 1 MB and is displayed cropped into a circle.

## 6. How the system works

### Application components

1. **React web frontend:** Displays navigation, tables, forms, settings, and summaries in the browser.
2. **Spring Boot backend:** Receives API requests, applies application rules, and returns results to the frontend.
3. **PostgreSQL database:** Persists shop and transaction records.

In normal use, the owner submits an action through the web interface. The frontend sends the request to the backend. The backend processes it and stores or retrieves records from PostgreSQL, then responds so the interface can show the updated result.

### Everyday shop workflow

1. **Create or access the owner account.** Register or sign in, then provide the requested shop details.
2. **Set up the product catalog.** Add product names, categories, costs, selling prices, and opening stock.
3. **Review inventory.** Check quantities and low-stock indicators. Record stock changes using the available stock actions.
4. **Record a sale.** Select the products and quantities, review the total, and enter the payment information.
5. **Track unpaid amounts.** If the sale is not fully paid, review the balance under Sales or Customer credit and record later repayments.
6. **Record expenses.** Enter shop costs in Expenses so they remain separate from incoming payments.
7. **Review payments and activity.** Use Payments to inspect recorded receipts, and Overview to find activity that needs follow-up.
8. **Maintain owner settings.** Update language, appearance, profile photo, and customer-facing payment references when needed.

### Example: recording a partly paid sale

An owner selects the products and quantities being purchased and records the amount received. The Sales screen indicates the payment status and remaining balance. The owner can later record a repayment against the correct customer balance and verify the updated amount in the relevant records.

## 7. Data and payment notes

- Payment methods and payment references are recorded for shop operations; saving a Mobile Money number or code does not connect to a provider.
- A payment reference is not proof that a transfer was completed. The owner must verify the payment through the appropriate provider or normal business process.
- The screenshots demonstrate application screens; they are not evidence of official tax, fiscal-receipt, or e-invoicing approval.
- Protect owner credentials and customer records. Use HTTPS and secure database credentials for production deployments.

## 8. Current scope and future work

This document describes the user-facing capabilities reflected in the current application. The broader [product requirements](../REAL-APPLICATION/IDUKA-product-requirements.md) also describe planned capabilities and items requiring validation; those should not be assumed to be available simply because they appear in the requirements.

In particular, direct payment-provider integrations, official fiscal-document compliance, and offline synchronization require separate implementation and verification before being relied upon.

## 9. Conclusion

IDUKA provides an owner-focused way to keep important shop records together and review them through connected screens. By organizing inventory, sales, customer balances, expenses, and payments, the system helps the owner follow everyday activity and identify records that need attention while keeping the owner in control of business decisions.

## Screenshot gallery

The four screenshots supplied for this project are embedded above in the Inventory, Sales, and Payments sections. The two Payments captures show the same system area.

For developer setup and validation commands, see the [project README](../README.md).
