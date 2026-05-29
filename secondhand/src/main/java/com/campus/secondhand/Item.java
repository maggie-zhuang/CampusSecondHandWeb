package com.campus.secondhand;

public class Item {
    private String itemId;
    private String title;
    private int price;
    private String sellerId;
    private String status;
    private String tags; // 標籤欄位 (例如: #書#文具)

    public Item(String itemId, String title, int price, String sellerId, String status, String tags) {
        this.itemId = itemId;
        this.title = title;
        this.price = price;
        this.sellerId = sellerId;
        this.status = status;
        this.tags = tags != null ? tags.trim() : "";
    }

    // 將物件轉為寫入檔案的 CSV 字串
    public String toCsvString() {
        return itemId + "," + title + "," + price + "," + sellerId + "," + status + "," + tags;
    }

    // 從檔案的一行文字解析出 Item 物件
    public static Item fromCsvString(String csvLine) {
        String[] data = csvLine.split(",");
        // 相容舊版 5 欄位資料的防呆機制
        if (data.length == 5) {
            return new Item(data[0], data[1], Integer.parseInt(data[2]), data[3], data[4], "");
        } else if (data.length == 6) {
            try {
                return new Item(data[0], data[1], Integer.parseInt(data[2]), data[3], data[4], data[5]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    // Getters and Setters
    public String getItemId() { return itemId; }
    public String getTitle() { return title; }
    public int getPrice() { return price; }
    public String getSellerId() { return sellerId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
}