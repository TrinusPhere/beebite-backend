package com.trinusphere.beebite.domain.fiscal.exception;

import com.trinusphere.beebite.domain.shared.exception.BusinessRuleException;

public class FiscalEmissionException extends BusinessRuleException {

    public FiscalEmissionException(String message) {
        super(message);
    }
}
