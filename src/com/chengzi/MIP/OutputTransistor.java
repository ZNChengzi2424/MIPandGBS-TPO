package com.chengzi.MIP;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * 结果输出，晶体管所需要信息
 * @Author dam
 * @create 2023/10/19 15:11
 */
//@NoArgsConstructor
public class OutputTransistor {
    /**
     * 晶体管x轴坐标
     */
    public int x;
    /**
     * 晶体管类型 0:NMOS放在下面 1:PMOS放在上面
     */
    public int y;
    /**
     * 源极所连接线网（不翻转的左边）
     */
    public String source;
    /**
     * 栅极所连接线网
     */
    public String gate;
    /**
     * 漏极所连接线网（不翻转的右边）
     */
    public String drain;
    /**
     * 沟道宽度 nm为单位，如果是微米，需要化成纳米
     */
    public int width;

    public OutputTransistor(int x, int y, String source, String gate, String drain, int width) {
        this.x = x;
        this.y = y;
        this.source = source;
        this.gate = gate;
        this.drain = drain;
        this.width = width;
    }

    @Override
    public String toString() {
        return "OutputTransistor{" +
                "x=" + x +
                ", y=" + y +
                ", source='" + source + '\'' +
                ", gate='" + gate + '\'' +
                ", drain='" + drain + '\'' +
                ", width=" + width +
                '}';
    }
}