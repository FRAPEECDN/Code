package com.fp.resilientrest.client;

import com.fp.resilientrest.model.ProductResponse;
import com.fp.resilientrest.model.Scenario;

public interface ProductClient {
    ProductResponse findById(long id, Scenario scenario);
}
