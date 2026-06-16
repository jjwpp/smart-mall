package com.example.smartmall.user.controller;

import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.PaymentRecord;
import com.example.smartmall.user.service.AlipayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 支付宝支付控制器
 */
@Tag(name = "支付宝支付")
@RestController
@RequestMapping("/api/pay")
public class PayController {

    @Resource
    private AlipayService alipayService;

    @Operation(summary = "创建支付并返回支付宝支付页面 HTML")
    @PostMapping("/create/{orderId}")
    public Result<String> create(@PathVariable Long orderId) {
        String form = alipayService.createPayment(orderId);
        return Result.ok(form);
    }

    @Operation(summary = "支付宝异步回调通知（支付宝服务端调用，无需认证）")
    @PostMapping("/notify")
    public String notify(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (Map.Entry<String, String[]> entry : requestParams.entrySet()) {
            String name = entry.getKey();
            String[] values = entry.getValue();
            String valueStr = "";
            for (int i = 0; i < values.length; i++) {
                valueStr = (i == values.length - 1) ? valueStr + values[i] : valueStr + values[i] + ",";
            }
            params.put(name, valueStr);
        }

        try {
            alipayService.handleNotify(params);
            return "success";
        } catch (Exception e) {
            return "fail";
        }
    }

    @Operation(summary = "查询订单支付状态")
    @GetMapping("/status/{orderId}")
    public Result<PaymentRecord> status(@PathVariable Long orderId) {
        PaymentRecord record = alipayService.queryStatus(orderId);
        return Result.ok(record);
    }
}
