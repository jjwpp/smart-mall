package com.example.smartmall.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.admin.mapper.MallOrderMapper;
import com.example.smartmall.admin.mapper.ProductMapper;
import com.example.smartmall.admin.mapper.SysUserMapper;
import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.Product;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 管理端 - 数据看板
 */
@Tag(name = "数据看板")
@RestController
@RequestMapping("/admin/dashboard")
public class DashboardController {

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private ProductMapper productMapper;

    @Resource
    private MallOrderMapper mallOrderMapper;

    @Operation(summary = "获取看板统计数据")
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> data = new LinkedHashMap<>();

        // KPI 卡片
        data.put("userCount", sysUserMapper.selectCount(null));
        data.put("productCount", productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getStatus, 1)));
        data.put("orderCount", mallOrderMapper.selectCount(null));
        data.put("todaySales", mallOrderMapper.selectTodaySales());

        // 月度销售趋势（补全 1-6 月）
        List<Map<String, Object>> rawMonthly = mallOrderMapper.selectMonthlySales();
        Map<Integer, BigDecimal> monthMap = new HashMap<>();
        for (Map<String, Object> row : rawMonthly) {
            Object m = row.get("month");
            Object a = row.get("amount");
            Integer month = m instanceof Long ? ((Long) m).intValue() : (Integer) m;
            BigDecimal amount = a instanceof BigDecimal ? (BigDecimal) a : new BigDecimal(a.toString());
            monthMap.put(month, amount);
        }
        List<Map<String, Object>> monthlySales = new ArrayList<>();
        String[] monthNames = {"1月", "2月", "3月", "4月", "5月", "6月"};
        for (int i = 1; i <= 6; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", monthNames[i - 1]);
            item.put("amount", monthMap.getOrDefault(i, BigDecimal.ZERO));
            monthlySales.add(item);
        }
        data.put("monthlySales", monthlySales);

        // 订单状态分布
        List<Map<String, Object>> rawStatus = mallOrderMapper.selectStatusDistribution();
        List<Map<String, Object>> statusDistribution = new ArrayList<>();
        for (Map<String, Object> row : rawStatus) {
            Map<String, Object> item = new LinkedHashMap<>();
            String status = (String) row.get("status");
            Object c = row.get("count");
            Integer count = c instanceof Long ? ((Long) c).intValue() : (Integer) c;
            item.put("status", status);
            item.put("count", count);
            statusDistribution.add(item);
        }
        data.put("orderStatusDistribution", statusDistribution);

        // 近7天每日订单量（补全无数据的日期）
        List<Map<String, Object>> rawWeek = mallOrderMapper.selectLast7DaysOrders();
        Map<String, Integer> dayMap = new LinkedHashMap<>();
        for (Map<String, Object> row : rawWeek) {
            Object d = row.get("date");
            Object c = row.get("count");
            String date = d.toString();
            Integer count = c instanceof Long ? ((Long) c).intValue() : (Integer) c;
            dayMap.put(date, count);
        }
        List<Map<String, Object>> last7Days = new ArrayList<>();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = 6; i >= 0; i--) {
            String date = LocalDate.now().minusDays(i).format(dtf);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", date.substring(5)); // MM-dd
            item.put("count", dayMap.getOrDefault(date, 0));
            last7Days.add(item);
        }
        data.put("last7DaysOrders", last7Days);

        // 热销商品 Top 5
        data.put("hotProducts", productMapper.selectHotProducts());

        return Result.ok(data);
    }
}
