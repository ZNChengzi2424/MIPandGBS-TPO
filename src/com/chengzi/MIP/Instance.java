package com.chengzi.MIP;

import java.util.ArrayList;
import java.util.List;

/**
 * @Author dam
 * @create 2023/10/20 14:18
 */
public class Instance {
    /**
     * 实例名称
     */
    public String name;
    /**
     * 引脚集合
     */
    public List<String> pinList;
    /**
     * 晶体管集合
     */
    public List<Transistor> transistorList;
    /**
     * nMos晶体管集合
     */
    public List<Transistor> nMosTransistorList;
    /**
     * pMos晶体管集合
     */
    public List<Transistor> pMosTransistorList;
    public int nMosNum;
    public int pMosNum;
    /**
     * 布局参考宽度
     */
    public double refWidth;

    public Instance() {
        this.pinList = new ArrayList<>();
        this.transistorList = new ArrayList<>();
        this.nMosTransistorList = new ArrayList<>();
        this.pMosTransistorList = new ArrayList<>();
    }
}

