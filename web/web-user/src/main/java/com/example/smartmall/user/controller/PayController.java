package com.example.smartmall.user.controller;

import com.example.smartmall.common.result.Result;
import com.example.smartmall.model.entity.PaymentRecord;
import com.example.smartmall.user.service.AlipayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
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

    /**
     * ★ 电脑网站支付：直接输出支付宝 form HTML，浏览器自动跳转收银台
     * 前端通过 window.open('/api/pay/page/{orderId}') 打开
     */
    @Operation(summary = "支付宝电脑网站支付页面（返回 HTML form，自动跳转）")
    @GetMapping("/page/{orderId}")
    public void pagePay(@PathVariable Long orderId, HttpServletResponse response) throws IOException {
        String form = alipayService.createPayment(orderId);
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        out.println("<!DOCTYPE html>");
        out.println("<html><head><meta charset=\"utf-8\"><title>跳转支付宝支付</title></head><body>");
        out.println(form);
        out.println("</body></html>");
        out.flush();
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

    @Operation(summary = "生成支付宝扫码支付二维码")
    @PostMapping("/qrcode/{orderId}")
    public Result<Map<String, String>> qrCode(@PathVariable Long orderId) {
        String qrCode = alipayService.createQrCode(orderId);
        Map<String, String> data = new HashMap<>();
        data.put("qrCode", qrCode);
        return Result.ok(data);
    }

    @Operation(summary = "查询订单支付状态")
    @GetMapping("/status/{orderId}")
    public Result<PaymentRecord> status(@PathVariable Long orderId) {
        PaymentRecord record = alipayService.queryStatus(orderId);
        return Result.ok(record);
    }

    /**
     * 支付同步跳转页面（支付宝支付完成后跳回）
     * 由于沙箱环境 notify-url 不可达，在此主动查询支付宝补偿更新订单状态
     */
    @Operation(summary = "支付完成同步跳转页面")
    @GetMapping("/success")
    public void success(@RequestParam(required = false) String out_trade_no,
                        @RequestParam(required = false) String trade_no,
                        HttpServletResponse response) throws IOException {
        // 主动查询支付宝，补偿更新订单状态（沙箱 notify 不可达时的兜底）
        String paymentStatus = "未知";
        if (out_trade_no != null && !out_trade_no.isEmpty()) {
            try {
                PaymentRecord record = alipayService.queryStatusByPaymentNo(out_trade_no);
                if (record != null && "PAID".equals(record.getStatus())) {
                    paymentStatus = "已支付";
                }
            } catch (Exception e) {
                // 查询失败不影响跳转
            }
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        out.println("<!DOCTYPE html>");
        out.println("<html><head><meta charset=\"utf-8\"><title>支付成功</title>");
        out.println("<style>body{font-family:sans-serif;text-align:center;padding-top:80px}h1{color:#52c41a}p{color:#666}a{color:#1677ff}</style>");
        out.println("</head><body>");
        out.println("<h1>✅ 支付完成</h1>");
        out.println("<p>支付状态：" + paymentStatus + "</p>");
        out.println("<p>正在返回订单页面...</p>");
        out.println("<script>setTimeout(function(){window.close();},1500);</script>");
        out.println("</body></html>");
        out.flush();
    }
}
