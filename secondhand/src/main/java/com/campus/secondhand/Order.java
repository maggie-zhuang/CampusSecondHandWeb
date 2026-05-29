package com.campus.secondhand;

public class Order {
    private String orderId;     // 訂單編號
    private String itemId;      // 商品編號
    private String buyerId;     // 買家學號
    private String meetupTime;  // 面交時間
    private String meetupPlace; // 面交地點

    public Order(String orderId, String itemId, String buyerId, String meetupTime, String meetupPlace) {
        this.orderId = orderId;
        this.itemId = itemId;
        this.buyerId = buyerId;
        this.meetupTime = meetupTime;
        this.meetupPlace = meetupPlace;
    }

    // 轉成 CSV 格式存檔
    public String toCsvString() {
        return orderId + "," + itemId + "," + buyerId + "," + meetupTime + "," + meetupPlace;
    }

    // 從 CSV 解析
    public static Order fromCsvString(String csvLine) {
        String[] data = csvLine.split(",");
        if (data.length == 5) {
            return new Order(data[0], data[1], data[2], data[3], data[4]);
        }
        return null;
    }

    // Getters
    public String getOrderId() { return orderId; }
    public String getItemId() { return itemId; }
    public String getBuyerId() { return buyerId; }
    public String getMeetupTime() { return meetupTime; }
    public String getMeetupPlace() { return meetupPlace; }
}