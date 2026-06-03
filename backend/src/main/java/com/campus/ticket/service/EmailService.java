package com.campus.ticket.service;

import com.campus.ticket.entity.Event;
import com.campus.ticket.entity.Order;
import com.campus.ticket.entity.TicketType;
import com.campus.ticket.entity.TransferListing;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    public void sendPaymentSuccessEmail(Order order, Event event, TicketType ticketType) {
        System.out.println("========== 模拟发送邮件 ==========");
        System.out.println("收件人: 用户ID " + order.getUserId());
        System.out.println("主题: 购票成功通知");
        System.out.println("-----------------------------------");
        System.out.println("您好！您已成功购票，详情如下：");
        if (event != null) {
            System.out.println("活动名称: " + event.getTitle());
            System.out.println("活动时间: " + event.getEventTime());
            System.out.println("活动场地: " + event.getVenue());
        }
        if (ticketType != null) {
            System.out.println("票种: " + ticketType.getName());
            System.out.println("单价: ¥" + ticketType.getPrice());
        }
        System.out.println("数量: " + order.getQuantity());
        System.out.println("订单号: " + order.getOrderNo());
        System.out.println("支付金额: ¥" + order.getTotalAmount());
        System.out.println("请凭二维码入场签到。");
        System.out.println("==================================");
    }

    public void sendOrderCancelledEmail(Order order, Event event, TicketType ticketType, String reason) {
        System.out.println("========== 模拟发送邮件 ==========");
        System.out.println("收件人: 用户ID " + order.getUserId());
        System.out.println("主题: 订单取消通知");
        System.out.println("-----------------------------------");
        System.out.println("您好！您的订单已被取消，详情如下：");
        if (event != null) {
            System.out.println("活动名称: " + event.getTitle());
            System.out.println("活动时间: " + event.getEventTime());
            System.out.println("活动场地: " + event.getVenue());
        }
        if (ticketType != null) {
            System.out.println("票种: " + ticketType.getName());
        }
        System.out.println("订单号: " + order.getOrderNo());
        System.out.println("数量: " + order.getQuantity());
        System.out.println("订单金额: ¥" + order.getTotalAmount());
        System.out.println("取消原因: " + reason);
        System.out.println("库存已恢复，如需购票请重新下单。");
        System.out.println("==================================");
    }

    public void sendTransferSuccessEmail(Order newOrder, Order originalOrder) {
        System.out.println("========== 模拟发送邮件 ==========");
        System.out.println("收件人: 用户ID " + newOrder.getUserId());
        System.out.println("主题: 转票购买成功通知");
        System.out.println("-----------------------------------");
        System.out.println("您好！您已成功购买转让票，详情如下：");
        System.out.println("新订单号: " + newOrder.getOrderNo());
        System.out.println("支付金额: ¥" + newOrder.getTotalAmount());
        System.out.println("数量: " + newOrder.getQuantity());
        System.out.println("请凭新二维码入场签到，原票二维码已失效。");
        System.out.println("==================================");
    }

    public void sendTicketSoldEmail(TransferListing listing, Order originalOrder) {
        System.out.println("========== 模拟发送邮件 ==========");
        System.out.println("收件人: 用户ID " + listing.getSellerId());
        System.out.println("主题: 转票出售成功通知");
        System.out.println("-----------------------------------");
        System.out.println("您好！您的转让票已成功出售，详情如下：");
        System.out.println("原订单号: " + originalOrder.getOrderNo());
        System.out.println("成交价格: ¥" + listing.getAskingPrice());
        System.out.println("买家ID: " + listing.getBuyerId());
        System.out.println("原票二维码已失效。");
        System.out.println("==================================");
    }
}
