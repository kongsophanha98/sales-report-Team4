package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.SaleTransaction;
import java.math.BigDecimal;
import java.util.Map;

public interface RunningTotals {
    void add(SaleTransaction t);

    long rows();

    BigDecimal revenue();

    Map<String, BigDecimal> revenueByCategory();
}
