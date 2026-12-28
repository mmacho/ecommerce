package com.shopstack.payments.internal.domain;

import com.shopstack.shared.error.ApiException;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * Deterministic sandbox gateway.
 *
 * <p>
 * An explicit scenario always wins (used by the UI and E2E tests). Otherwise the card
 * number decides: a card ending in {@code 0002} is declined, {@code 0003} simulates a
 * network timeout and anything else is approved. Real integrations must never trust these
 * values.
 */
public final class PaymentSimulator {

	private PaymentSimulator() {
	}

	public static PaymentOutcome simulate(String cardNumber, @Nullable String scenario) {
		String digits = normalizeCardNumber(cardNumber);
		String outcome = resolveOutcome(digits, scenario);
		return toPaymentOutcome(digits, outcome);
	}

	private static String normalizeCardNumber(String cardNumber) {
		String digits = cardNumber == null ? "" : cardNumber.replaceAll("\\s", "");
		if (!digits.matches("\\d{13,19}") || !passesLuhn(digits)) {
			throw new ApiException.BadRequest("Card number is invalid (expected 13-19 digits, Luhn).");
		}
		return digits;
	}

	private static String resolveOutcome(String digits, @Nullable String scenario) {
		if (scenario != null && !scenario.isBlank()) {
			return scenario;
		}
		return switch (digits.substring(digits.length() - 4)) {
			case "0002" -> "DECLINED";
			case "0003" -> "TIMEOUT";
			default -> "APPROVED";
		};
	}

	private static PaymentOutcome toPaymentOutcome(String digits, String outcome) {
		return switch (outcome.toUpperCase(Locale.ROOT)) {
			case "APPROVED" -> new PaymentOutcome.Approved("SIM-" + digits.substring(digits.length() - 4));
			case "DECLINED" -> new PaymentOutcome.Declined("Insufficient funds");
			case "TIMEOUT" -> new PaymentOutcome.GatewayError("Payment provider timed out");
			default -> throw new ApiException.BadRequest(
					"Unknown payment scenario '%s' (use APPROVED, DECLINED or TIMEOUT)".formatted(outcome));
		};
	}

	private static boolean passesLuhn(String digits) {
		int sum = 0;
		boolean doubleDigit = false;
		for (int i = digits.length() - 1; i >= 0; i--) {
			int digit = digits.charAt(i) - '0';
			if (doubleDigit) {
				digit *= 2;
				if (digit > 9) {
					digit -= 9;
				}
			}
			sum += digit;
			doubleDigit = !doubleDigit;
		}
		return sum % 10 == 0;
	}

}
