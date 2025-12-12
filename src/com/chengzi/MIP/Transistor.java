package com.chengzi.MIP;

import lombok.AllArgsConstructor;

/**
 * @Author dam
 * @create 2023/10/19 15:15
 */
@AllArgsConstructor
public class Transistor extends OutputTransistor {
    public int code;
    /**
     * 晶体管名称
     */
    public String name;
    public int height;
    public int sourceCode;
    public int gateCode;
    public int drainCode;

    public Transistor(int x, int y, String source, String gate, String drain, int width, String name) {
        super(x, y, source, gate, drain, width);
        this.name = name;
    }

    public Transistor(int x, int y, String source, String gate, String drain, int width, int height, String name) {
        super(x, y, source, gate, drain, width);
        this.name = name;
        this.height = height;
    }

    // 深克隆
    public Transistor(Transistor t) {
        this.name = t.name;
        this.code = t.code;
        this.x = t.x;
        this.y = t.y;
        this.source = t.source;
        this.gate = t.gate;
        this.drain = t.drain;
        this.width = t.width;
        this.height = t.height;
        this.sourceCode = t.sourceCode;
        this.gateCode = t.gateCode;
        this.drainCode = t.drainCode;
    }

    @Override
    public Transistor clone() {
        return new Transistor(this);
    }

    @Override
    public String toString() {
        return "Transistor{" +
                "name='" + name + '\'' +
                ", code=" + code +
                ", x=" + x +
                ", y=" + y +
                ", source='" + source + '\'' +
                ", gate='" + gate + '\'' +
                ", drain='" + drain + '\'' +
                ", width=" + width +
                '}';
    }
}
