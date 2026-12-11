package com.mindops.ragservice.application.port.in;

import com.mindops.ragservice.application.model.AnswerResult;
import com.mindops.ragservice.application.model.VerifiedIdentity;

public interface AnswerQuestionPort {
    AnswerResult answer(String question, VerifiedIdentity identity);
}
