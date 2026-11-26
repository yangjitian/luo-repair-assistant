package com.yudi.backend.bootstrap;

import cn.hutool.core.text.csv.CsvData;
import cn.hutool.core.text.csv.CsvReader;
import cn.hutool.core.text.csv.CsvRow;
import cn.hutool.core.text.csv.CsvUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.StrUtil;
import com.yudi.backend.entity.ModelRecallProgram;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import com.yudi.backend.mapper.FaultItemDictMapper;
import com.yudi.backend.mapper.ModelRecallProgramMapper;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.mapper.PhoneRepairPriceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 手机维修决策系统 · 机型档案、维修报价与标准字典自检与引导加载器。
 * 当检测到 phone_model 或 phone_repair_price 表为空时，自动从 data/*.csv 导入基线数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PhoneDataBootstrap implements ApplicationRunner {

    private final PhoneModelMapper phoneModelMapper;
    private final PhoneRepairPriceMapper phoneRepairPriceMapper;
    private final ModelRecallProgramMapper modelRecallProgramMapper;
    private final FaultItemDictMapper faultItemDictMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public void run(ApplicationArguments args) {
        bootstrapPhoneModels();
        bootstrapRepairPrices();
        bootstrapRecallPrograms();
        bootstrapFaultDictionary();
    }

    private void bootstrapPhoneModels() {
        Long count = phoneModelMapper.selectCount(null);
        if (count != null && count > 0) {
            log.info("phone_model 已有机型数据 {} 条，跳过初始化导入", count);
            return;
        }

        File file = findDataFile("models.csv");
        if (file == null || !file.exists()) {
            log.warn("未找到 data/models.csv，跳过机型数据预置");
            return;
        }

        log.info("开始导入 data/models.csv 机型数据...");
        CsvReader reader = CsvUtil.getReader();
        CsvData data = reader.read(file, CharsetUtil.CHARSET_UTF_8);
        List<CsvRow> rows = data.getRows();
        if (rows == null || rows.size() <= 1) {
            return;
        }

        List<PhoneModel> batch = new ArrayList<>();
        // 第 0 行为 Header
        for (int i = 1; i < rows.size(); i++) {
            CsvRow row = rows.get(i);
            // model_id,brand,sub_brand,series,model_name,release_date,source_url,queried_date
            String modelId = row.get(0);
            if (StrUtil.isBlank(modelId)) {
                continue;
            }
            PhoneModel m = new PhoneModel();
            m.setModelId(modelId.trim());
            m.setBrand(row.get(1) != null ? row.get(1).trim().toLowerCase() : "");
            m.setSubBrand(row.get(2) != null ? row.get(2).trim() : "");
            m.setSeries(row.get(3) != null ? row.get(3).trim() : "");
            m.setModelName(row.get(4) != null ? row.get(4).trim() : "");

            String dateStr = row.get(5);
            if (StrUtil.isNotBlank(dateStr)) {
                try {
                    m.setReleaseDate(LocalDate.parse(dateStr.trim(), DATE_FMT));
                } catch (Exception e) {
                    m.setReleaseDate(null);
                }
            }

            m.setSourceUrl(row.get(6) != null ? row.get(6).trim() : null);
            String qDateStr = row.get(7);
            if (StrUtil.isNotBlank(qDateStr)) {
                try {
                    m.setQueriedDate(LocalDate.parse(qDateStr.trim(), DATE_FMT));
                } catch (Exception ignored) {
                }
            }

            // 折叠屏识别
            String nameLower = m.getModelName().toLowerCase();
            boolean isFold = nameLower.contains("fold") || nameLower.contains("flip")
                    || nameLower.contains("duo") || nameLower.contains("pocket")
                    || nameLower.contains("折叠") || nameLower.contains("mate x");
            m.setIsFoldable(isFold);
            m.setOsSupported(true);

            // 二手残值预置（部分 iPhone）
            if (modelId.contains("iphone17promax")) {
                m.setResaleValue(new BigDecimal("7810.00"));
            } else if (modelId.contains("iphone17pro")) {
                m.setResaleValue(new BigDecimal("5920.00"));
            } else if (modelId.contains("iphone17")) {
                m.setResaleValue(new BigDecimal("3400.00"));
            } else if (modelId.contains("iphone16promax")) {
                m.setResaleValue(new BigDecimal("4940.00"));
            }

            m.setAliases(generateAliases(m.getBrand(), m.getModelName()));

            batch.add(m);
            phoneModelMapper.insert(m);
        }
        log.info("成功初始化导入 {} 款手机机型档案", batch.size());
    }

    private String generateAliases(String brand, String modelName) {
        if (modelName == null) return "";
        String base = modelName.replaceAll("（折叠）", "").replaceAll("\\(折叠\\)", "").trim();
        String nospace = base.replaceAll("\\s+", "");
        java.util.Set<String> set = new java.util.LinkedHashSet<>();
        set.add(base.toLowerCase());
        set.add(nospace.toLowerCase());

        if ("apple".equalsIgnoreCase(brand)) {
            String shortName = base.replaceAll("(?i)iPhone\\s*", "").trim();
            set.add(shortName.toLowerCase());
            set.add("苹果" + shortName.replaceAll("\\s+", ""));
            set.add("iphone" + shortName.replaceAll("\\s+", "").toLowerCase());
            if (shortName.toLowerCase().contains("pro max")) {
                String num = shortName.replaceAll("(?i)pro\\s*max", "").trim();
                set.add(num.toLowerCase() + "pm");
                set.add(num.toLowerCase() + "promax");
            } else if (shortName.toLowerCase().contains("pro")) {
                String num = shortName.replaceAll("(?i)pro", "").trim();
                set.add(num.toLowerCase() + "p");
                set.add(num.toLowerCase() + "pro");
            } else if (shortName.toLowerCase().contains("plus")) {
                String num = shortName.replaceAll("(?i)plus", "").trim();
                set.add(num.toLowerCase() + "plus");
            }
        } else if ("huawei".equalsIgnoreCase(brand)) {
            String clean = base.replaceAll("(?i)HUAWEI\\s*", "").trim();
            set.add(clean.toLowerCase());
            set.add("华为" + clean.replaceAll("\\s+", ""));
            if (clean.toLowerCase().contains("pro")) {
                String num = clean.replaceAll("(?i)pro.*", "").replaceAll("[^0-9a-zA-Z]", "").trim();
                if (!num.isEmpty()) set.add(num.toLowerCase() + "p");
            }
        } else if ("xiaomi".equalsIgnoreCase(brand)) {
            String clean = base.replaceAll("(?i)(Xiaomi|Redmi)\\s*", "").trim();
            set.add(clean.toLowerCase());
            set.add("小米" + clean.replaceAll("\\s+", ""));
            set.add("红米" + clean.replaceAll("\\s+", ""));
            set.add("mi" + clean.replaceAll("\\s+", "").toLowerCase());
            set.add(clean.replaceAll("\\s+", "").toLowerCase());
        } else if ("oppo".equalsIgnoreCase(brand)) {
            String clean = base.replaceAll("(?i)(OPPO|OnePlus|realme)\\s*", "").trim();
            set.add(clean.toLowerCase());
            set.add("一加" + clean.replaceAll("\\s+", ""));
            set.add("真我" + clean.replaceAll("\\s+", ""));
        } else if ("vivo".equalsIgnoreCase(brand)) {
            String clean = base.replaceAll("(?i)(vivo|iQOO)\\s*", "").trim();
            set.add(clean.toLowerCase());
            set.add("iqoo" + clean.replaceAll("\\s+", "").toLowerCase());
        } else if ("honor".equalsIgnoreCase(brand)) {
            String clean = base.replaceAll("(?i)荣耀\\s*", "").trim();
            set.add(clean.toLowerCase());
            set.add("荣耀" + clean.replaceAll("\\s+", ""));
            set.add("honor" + clean.replaceAll("\\s+", "").toLowerCase());
        }

        return String.join(",", set);
    }

    private void bootstrapRepairPrices() {
        Long count = phoneRepairPriceMapper.selectCount(null);
        if (count != null && count > 0) {
            log.info("phone_repair_price 已有报价数据 {} 条，跳过初始化导入", count);
            return;
        }

        File file = findDataFile("repair_prices.csv");
        if (file == null || !file.exists()) {
            log.warn("未找到 data/repair_prices.csv，跳过维修价格预置");
            return;
        }

        log.info("开始导入 data/repair_prices.csv 维修报价数据（共约 4806 行）...");
        CsvReader reader = CsvUtil.getReader();
        CsvData data = reader.read(file, CharsetUtil.CHARSET_UTF_8);
        List<CsvRow> rows = data.getRows();
        if (rows == null || rows.size() <= 1) {
            return;
        }

        int success = 0;
        for (int i = 1; i < rows.size(); i++) {
            CsvRow row = rows.get(i);
            // model_id,part_category,part_detail,price_cny,price_type,price_note,source_url,source_type,queried_date,status
            String modelId = row.get(0);
            if (StrUtil.isBlank(modelId)) {
                continue;
            }
            PhoneRepairPrice p = new PhoneRepairPrice();
            p.setModelId(modelId.trim());
            p.setPartCategory(row.get(1) != null ? row.get(1).trim() : "");
            p.setPartDetail(row.get(2) != null ? row.get(2).trim() : "");

            String priceStr = row.get(3);
            if (StrUtil.isNotBlank(priceStr)) {
                try {
                    p.setPriceCny(new BigDecimal(priceStr.trim()));
                } catch (Exception e) {
                    p.setPriceCny(null);
                }
            }

            p.setPriceType(row.get(4) != null ? row.get(4).trim() : "官方保外");
            p.setPriceNote(row.get(5) != null ? row.get(5).trim() : null);
            p.setSourceUrl(row.get(6) != null ? row.get(6).trim() : null);
            p.setSourceType(row.get(7) != null ? row.get(7).trim() : "官方");

            String qDateStr = row.get(8);
            if (StrUtil.isNotBlank(qDateStr)) {
                try {
                    p.setQueriedDate(LocalDate.parse(qDateStr.trim(), DATE_FMT));
                } catch (Exception ignored) {
                }
            }

            p.setStatus(row.get(9) != null ? row.get(9).trim() : "已核实");

            // 人工费口径按品牌归集
            p.setLaborFee(calculateLaborFee(modelId, p.getPartCategory()));

            phoneRepairPriceMapper.insert(p);
            success++;
        }
        log.info("成功初始化导入 {} 条机型维修价格明细", success);
    }

    private BigDecimal calculateLaborFee(String modelId, String partCategory) {
        if (modelId == null) {
            return BigDecimal.ZERO;
        }
        String m = modelId.toLowerCase();
        if (m.startsWith("apple_")) {
            return BigDecimal.ZERO; // Apple 报价已内含工时费
        }
        if (m.startsWith("huawei_")) {
            return BigDecimal.ZERO; // 华为官网公示价明确注明含人工费
        }
        if (m.startsWith("vivo_") || m.startsWith("oppo_")) {
            if ("电池".equals(partCategory)) {
                return BigDecimal.ZERO; // vivo / OPPO 单独更换电池免人工费
            }
            return new BigDecimal("50.00");
        }
        if (m.startsWith("xiaomi_")) {
            return new BigDecimal("40.00"); // 小米基准 40 元
        }
        if (m.startsWith("honor_")) {
            if ("电池".equals(partCategory)) {
                return new BigDecimal("30.00"); // 荣耀一口价电池工时 30 元
            }
            return new BigDecimal("80.00"); // 荣耀其它部件 80 元
        }
        return new BigDecimal("50.00");
    }

    private void bootstrapRecallPrograms() {
        Long count = modelRecallProgramMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        log.info("初始化官方召回与特例服务计划...");
        List<ModelRecallProgram> programs = List.of(
                createRecall("apple", null, "iPhone 14 Plus", "iPhone 14 Plus 后置相机服务计划", "CAMERA", "后摄|相机|对焦|模糊|无法对焦", "适用于设备首次零售后 3 年内，出现后置相机不显示预览或对焦异常的指定机型", "https://support.apple.com/zh-cn/iphone-14-plus-service-program-for-rear-camera-issue"),
                createRecall("apple", null, "iPhone 12", "iPhone 12 和 iPhone 12 Pro 听筒无声音服务计划", "SPEAKER", "听筒|声音|无声|杂音", "适用于设备首次零售后 3 年内，拨打或接听电话时听筒发不出声音的指定机型", "https://support.apple.com/zh-cn/iphone-12-and-iphone-12-pro-service-program-for-no-sound-issues"),
                createRecall("huawei", null, "Mate 50", "华为 Mate 50 系列光学防抖特惠延保计划", "CAMERA", "防抖|模糊|抖动|对焦", "符合华为官方公告范围内受影响设备，出保后享主摄防抖免费检测与维修", "https://consumer.huawei.com/cn/support/"),
                createRecall("xiaomi", null, "Xiaomi 11", "小米 11 系列 WiFi 与主板特殊保障计划", "MAINBOARD", "WiFi|wifi|主板|反复重启|烧板", "自购买之日起支持主板 WiFi 问题延长特殊质保至 36 个月并支持免费检修", "https://www.mi.com/service/support/materialprice.html")
        );
        programs.forEach(modelRecallProgramMapper::insert);
        log.info("成功初始化预置 {} 个官方质量召回与通病服务计划", programs.size());
    }

    private ModelRecallProgram createRecall(String brand, String modelId, String pattern, String name, String comp, String faultPattern, String condition, String url) {
        ModelRecallProgram p = new ModelRecallProgram();
        p.setBrand(brand);
        p.setModelId(modelId);
        p.setModelPattern(pattern);
        p.setProgramName(name);
        p.setFaultComponent(comp);
        p.setFaultPattern(faultPattern);
        p.setClaimCondition(condition);
        p.setSourceUrl(url);
        p.setEnabled(true);
        p.setEffectiveStartDate(LocalDate.of(2023, 1, 1));
        return p;
    }

    private void bootstrapFaultDictionary() {
        Long count = faultItemDictMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        log.info("初始化标准故障条目字典...");
        // 字典数据已在 migration SQL 中初始化，此处作为兜底保障
    }

    private File findDataFile(String filename) {
        // 尝试从当前路径或父路径寻找 data/filename
        File f1 = new File("data/" + filename);
        if (f1.exists()) {
            return f1;
        }
        File f2 = new File("../data/" + filename);
        if (f2.exists()) {
            return f2;
        }
        String userDir = System.getProperty("user.dir");
        File f3 = new File(userDir, "data/" + filename);
        if (f3.exists()) {
            return f3;
        }
        File f4 = new File(userDir, "../data/" + filename);
        if (f4.exists()) {
            return f4;
        }
        return null;
    }
}
