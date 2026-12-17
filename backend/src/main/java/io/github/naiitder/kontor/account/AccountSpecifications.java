package io.github.naiitder.kontor.account;

import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.AccountStatus;
import io.github.naiitder.kontor.ledger.AccountType;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

final class AccountSpecifications {

    private AccountSpecifications(){
    }

    static Specification<Account> isCustomer(){
        return (root, query, cb) ->
                cb.equal(root.get("type"), AccountType.CUSTOMER);
    }

    static Specification<Account> matchesText(String text){
        String namePattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT))+"%";
        String ibanPattern = "%"+escapeLike(text.replace(" ", "").toUpperCase(Locale.ROOT))+"%";
        return (root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.<String>get("name")),namePattern,'\\'),
                cb.like(root.<String>get("iban"),ibanPattern,'\\')
        );
    }

    static Specification<Account> hasStatus(AccountStatus status){
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Account> hasCurrency(String currency){
        return (root, query, cb) -> cb.equal(root.get("currency"),currency);
    }


    private static String escapeLike(String value){
        return value.replace("\\","\\\\").replace("%","\\%").replace("_", "\\_");
    }
}
