package com.campus.secondhand;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class PlatformManager {
    private final String FILE_NAME = System.getProperty("user.dir") + File.separator + "items.txt";
    private final String USER_FILE = System.getProperty("user.dir") + File.separator + "users.txt";
    private final String ORDER_FILE = System.getProperty("user.dir") + File.separator + "orders.txt";
    private final String FAVORITE_FILE = System.getProperty("user.dir") + File.separator + "favorites.txt";

    // 檢查使用者帳密是否正確
    public boolean verifyUser(String userId, String password) {
        if ("admin".equals(userId) && "admin".equals(password)) {
            return true;
        }
        File file = new File(USER_FILE);
        if (!file.exists()) return false;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] uData = line.split(",");
                if (uData.length == 2) {
                    if (uData[0].equals(userId) && uData[1].equals(password)) {
                        return true;
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("讀取使用者檔案失敗");
        }
        return false;
    }

    // 註冊新使用者 (寫入檔案)
    public boolean registerUser(String userId, String password) {
        if ("admin".equalsIgnoreCase(userId)) return false;

        File file = new File(USER_FILE);
        if (file.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] uData = line.split(",");
                    if (uData.length > 0 && uData[0].equals(userId)) {
                        return false; 
                    }
                }
            } catch (IOException e) { /* ignore */ }
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(USER_FILE, true), StandardCharsets.UTF_8))) {
            bw.write(userId + "," + password);
            bw.newLine();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // 從文字檔載入所有商品
    public List<Item> loadFromFile() {
        List<Item> list = new ArrayList<>();
        File file = new File(FILE_NAME);
        if (!file.exists()) return list;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                Item item = Item.fromCsvString(line);
                if (item != null) list.add(item);
            }
        } catch (IOException e) {
            System.err.println("讀取檔案失敗: " + e.getMessage());
        }
        return list;
    }

    // 將清單同步回文字檔
    public void saveToFile(List<Item> list) {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(FILE_NAME), StandardCharsets.UTF_8))) {
            for (Item item : list) {
                bw.write(item.toCsvString());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("寫入檔案失敗: " + e.getMessage());
        }
    }

    // 上架新商品
    public void addItem(Item item) {
        List<Item> list = loadFromFile();
        list.add(item);
        saveToFile(list);
    }

    // 修改商品狀態
    public void updateStatus(String itemId, String newStatus) {
        List<Item> list = loadFromFile();
        for (Item item : list) {
            if (item.getItemId().equals(itemId)) {
                item.setStatus(newStatus);
                break;
            }
        }
        saveToFile(list);
    }

    // 根據關鍵字或 Hashtag 篩選商品
    public List<Item> searchItems(String keyword) {
        List<Item> allItems = loadFromFile();
        if (keyword == null || keyword.trim().isEmpty()) {
            return allItems;
        }
        String cleanKeyword = keyword.trim().toLowerCase();
        return allItems.stream()
                .filter(item -> {
                    boolean matchTitle = item.getTitle().toLowerCase().contains(cleanKeyword);
                    boolean matchTags = item.getTags() != null && item.getTags().toLowerCase().contains(cleanKeyword);
                    return matchTitle || matchTags;
                })
                .collect(Collectors.toList());
    }

    // 根據商品編號尋找單一商品
    public Item getItemById(String itemId) {
        return loadFromFile().stream()
                .filter(item -> item.getItemId().equals(itemId))
                .findFirst()
                .orElse(null);
    }

    // 找出某個賣家上架的所有商品
    public List<Item> getItemsBySeller(String sellerId) {
        return loadFromFile().stream()
                .filter(item -> item.getSellerId().equals(sellerId))
                .collect(Collectors.toList());
    }

    // 儲存新訂單
    public void saveOrder(Order order) {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(ORDER_FILE, true), StandardCharsets.UTF_8))) {
            bw.write(order.toCsvString());
            bw.newLine();
        } catch (IOException e) {
            System.err.println("儲存訂單失敗");
        }
    }

    // 根據商品編號尋找對應的訂單
    public Order getOrderByItemId(String itemId) {
        File file = new File(ORDER_FILE);
        if (!file.exists()) return null;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                Order order = Order.fromCsvString(line);
                if (order != null && order.getItemId().equals(itemId)) {
                    return order;
                }
            }
        } catch (IOException e) { /* ignore */ }
        return null;
    }

    // 加入我的最愛
    public void addFavorite(String userId, String itemId) {
        if (isFavorite(userId, itemId)) return;
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(FAVORITE_FILE, true), StandardCharsets.UTF_8))) {
            bw.write(userId + "," + itemId);
            bw.newLine();
        } catch (IOException e) {
            System.err.println("儲存最愛失敗");
        }
    }

    // 移除我的最愛
    public void removeFavorite(String userId, String itemId) {
        File file = new File(FAVORITE_FILE);
        if (!file.exists()) return;

        List<String> keptLines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] data = line.split(",");
                if (data.length == 2 && data[0].equals(userId) && data[1].equals(itemId)) {
                    continue; 
                }
                keptLines.add(line);
            }
        } catch (IOException e) { /* ignore */ }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (String line : keptLines) {
                bw.write(line);
                bw.newLine();
            }
        } catch (IOException e) { /* ignore */ }
    }

    // 檢查是否已收藏
    public boolean isFavorite(String userId, String itemId) {
        File file = new File(FAVORITE_FILE);
        if (!file.exists()) return false;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] data = line.split(",");
                if (data.length == 2 && data[0].equals(userId) && data[1].equals(itemId)) {
                    return true;
                }
            }
        } catch (IOException e) { /* ignore */ }
        return false;
    }

    // 獲取使用者的最愛清單
    public List<Item> getUserFavorites(String userId) {
        File file = new File(FAVORITE_FILE);
        List<String> favItemIds = new ArrayList<>();
        if (file.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] data = line.split(",");
                    if (data.length == 2 && data[0].equals(userId)) {
                        favItemIds.add(data[1]);
                    }
                }
            } catch (IOException e) { /* ignore */ }
        }
        List<Item> allItems = loadFromFile();
        return allItems.stream()
                .filter(item -> favItemIds.contains(item.getItemId()))
                .collect(Collectors.toList());
    }
}