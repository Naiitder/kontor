package io.github.naiitder.kontor.account;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class SwissIbanGenerator {

    private static final String COUNTRY_CODE = "CH";
    private static final String BANK_IID = "99999";
    private static final long ACCOUNT_NUMBER_BOUND = 1_000_000_000_000L;

    private final SecureRandom random = new SecureRandom();

    public String generate(){
        String accountNumber = "%012d".formatted(random.nextLong(ACCOUNT_NUMBER_BOUND));
        String bban = BANK_IID + accountNumber;
        int checkDigits = 98 - mod97(bban + COUNTRY_CODE + "00");
        return COUNTRY_CODE+"%02d".formatted(checkDigits)+bban;
    }

    public static boolean isValid(String iban){
        if(iban == null || !iban.matches("CH\\d{7}[0-9A-Z]{12}")){
            return false;
        }
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        return mod97(rearranged) == 1;
    }

    private static int   mod97(String value){
        int remainder = 0;
        for (char c : value.toCharArray()){
            int digit = Character.isDigit(c) ? c - '0' : c- 'A'+10;
            remainder = (digit < 10)
                    ? (remainder * 10 + digit) % 97
                    : (remainder * 100 +digit) % 97;
        }
        return remainder;
    }
}
