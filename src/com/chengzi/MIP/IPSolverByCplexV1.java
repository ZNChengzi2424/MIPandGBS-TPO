package com.chengzi.MIP;

import ilog.concert.*;
import ilog.cplex.IloCplex;
import lombok.Data;

import java.util.*;

/**
 * 建立整数规划模型进行求解
 *
 * @Author dam
 * @create 2023/10/19 15:24
 */
@Data
public class IPSolverByCplexV1 {
    private static final int M = 1000000;
    private int TIME_LIMIT_SECOND = 60;
    private double gap;
    private boolean isBest;
    private double bestObjValue;
    private double currentObjValue;
    private double relativeGap;

    /**
     * 求解
     *
     * @param instance 实例
     * @return
     */
    public List<Transistor> solve(Instance instance, int second) throws Exception {
        List<Transistor> transistorList = instance.transistorList;
        this.TIME_LIMIT_SECOND = second;
        System.out.println("----------------------------------------混合整数规模模型求解-----------------------------------");
        System.out.println("案例名称：" + instance.name);
        System.out.println("总晶体管数量：" + transistorList.size());
        System.out.println("nmos数量：" + instance.nMosTransistorList.size());
        System.out.println("pmos数量：" + instance.pMosTransistorList.size());

        //// 数据处理
        /// 给每个线网设置一个整数编码
        Map<String, Integer> netAndCodeMap = codeNet(transistorList);
        List<String> netList = new ArrayList<>(netAndCodeMap.keySet());

        IloCplex cplex = new IloCplex();

        //// 决策变量
        // 排布晶体管所使用的宽度
        IloIntVar width = cplex.intVar(0, Math.max(instance.nMosNum, instance.pMosNum) * 2 + 1);
        // 每个晶体管是否翻转
        IloIntVar[] fArr = new IloIntVar[transistorList.size()];
        // 每个晶体管的x坐标 整数值
        IloIntVar[] xArr = new IloIntVar[transistorList.size()];
        // 每个晶体管的源极编码（左）
        IloNumExpr[] leftArr = new IloNumExpr[transistorList.size()];
        // 每个晶体管的源极编码（右）
        IloNumExpr[] rightArr = new IloNumExpr[transistorList.size()];
        // 0-1辅助变量，zArr[i][j]表示z1，zArr[j][i]表示z2
        IloIntVar[][] zArr = new IloIntVar[transistorList.size()][transistorList.size()];
        // 同上作用
        IloIntVar[][] qArr = new IloIntVar[transistorList.size()][transistorList.size()];
        initVariable1(instance, transistorList, netAndCodeMap, cplex, width, fArr, xArr, leftArr, rightArr);
        // 第i个晶体管和第j个晶体管是否共用有源区，如果共用的话，j在i的右边
        IloIntVar[][] aArr = new IloIntVar[transistorList.size()][transistorList.size()];
        // 第i个晶体管和第j个晶体管是否共用栅极
        IloIntVar[][] bArr = new IloIntVar[transistorList.size()][transistorList.size()];
        initVariable2(transistorList, cplex, aArr, bArr, zArr, qArr);

        //// 约束
        for (int i = 0; i < transistorList.size(); i++) {
            for (int j = 0; j < transistorList.size(); j++) {
                if (i == j) {
                    continue;
                }
                Transistor transistorI = transistorList.get(i);
                Transistor transistorJ = transistorList.get(j);

                /// 约束如果rightArr[i]=leftArr[j]，第i、j个晶体管就可以选择是否共用有源区，a_ij可以为0或者为1；否则，不可以共用有源区，a_ij=0
                if (transistorI.y == transistorJ.y) {
                    IloNumExpr expr1 = cplex.diff(rightArr[i], leftArr[j]);
                    cplex.addLe(expr1, cplex.prod(M, cplex.diff(1, aArr[i][j])));
                    IloNumExpr expr2 = cplex.diff(rightArr[i], leftArr[j]);
                    cplex.addGe(expr2, cplex.prod(-M, cplex.diff(1, aArr[i][j])));

                    /// 如果i,j晶体管共用有源区，即aArr_ij=1，x_i+1=x_j
                    IloNumExpr expr3 = cplex.sum(cplex.sum(xArr[i], 1), cplex.prod(cplex.diff(1, aArr[i][j]), M));
                    cplex.addLe(xArr[j], expr3);
                    IloNumExpr expr4 = cplex.sum(xArr[j], cplex.prod(cplex.diff(1, aArr[i][j]), M));
                    cplex.addLe(cplex.sum(xArr[i], 1), expr4);
                }

            }
        }
        for (int i = 0; i < transistorList.size() - 1; i++) {
            for (int j = i + 1; j < transistorList.size(); j++) {
                Transistor transistorI = transistorList.get(i);
                Transistor transistorJ = transistorList.get(j);

                // z1+z2=1
                cplex.addEq(cplex.sum(zArr[i][j], zArr[j][i]), 1);
                // q1+q2=1
                cplex.addEq(cplex.sum(qArr[i][j], qArr[j][i]), 1);

                if (transistorI.y == transistorJ.y) {
                    /// 如果i,j晶体管没有共用有源区，x_i-x_j>=2或者x_j-x_i>=2
                    IloNumExpr expr6 = cplex.sum(cplex.sum(cplex.prod(cplex.sum(aArr[i][j], aArr[j][i]), M), cplex.prod(M, qArr[i][j])), xArr[i]);
                    cplex.addGe(expr6, cplex.sum(xArr[j], 2));
                    IloNumExpr expr7 = cplex.sum(xArr[j], cplex.sum(cplex.prod(M, qArr[j][i]), cplex.prod(cplex.sum(aArr[i][j], aArr[j][i]), M)));
                    cplex.addLe(cplex.sum(xArr[i], 2), expr7);
                } else {
                    /// 如果i,j晶体管栅极所连接线网相同，可以选择是否共用栅极，b_ij可以为0或者为1；否则，不可以共用栅极，b_ij=0
                    int giDiffGj = netAndCodeMap.get(transistorI.gate) - netAndCodeMap.get(transistorJ.gate);
                    cplex.addLe(giDiffGj, cplex.prod(M, cplex.diff(1, bArr[i][j])));
                    cplex.addGe(giDiffGj, cplex.prod(-M, cplex.diff(1, bArr[i][j])));

                    /// 如果i,j共用栅极，即b_ij=1，x_i = x_j;否则x_i != x_j
                    IloNumExpr expr8 = cplex.sum(xArr[j], cplex.prod(cplex.diff(1, bArr[i][j]), M));
                    cplex.addLe(xArr[i], expr8);
                    IloNumExpr expr9 = cplex.sum(xArr[i], cplex.prod(cplex.diff(1, bArr[i][j]), M));
                    cplex.addLe(xArr[j], expr9);
                    IloNumExpr expr10 = cplex.sum(cplex.prod(M, bArr[i][j]), cplex.sum(cplex.prod(M, zArr[i][j]), xArr[i]));
                    cplex.addGe(expr10, cplex.sum(xArr[j], 1));
                    IloNumExpr expr11 = cplex.sum(cplex.sum(cplex.prod(M, zArr[j][i]), xArr[j]), cplex.prod(M, bArr[i][j]));
                    cplex.addGe(expr11, cplex.sum(xArr[i], 1));
                }
            }
        }
        /// 避免出现有源区凹槽
        for (int i = 0; i < transistorList.size(); i++) {
            for (int j = 0; j < transistorList.size(); j++) {
                for (int k = 0; k < transistorList.size(); k++) {
                    if (i == j || i == k || j == k) {
                    } else {
                        if (transistorList.get(i).y == transistorList.get(j).y && transistorList.get(j).y == transistorList.get(k).y) {
//                            System.out.println(transistorList.get(i).name+">>"+transistorList.get(j).name+">>"+transistorList.get(k).name);
                            //--if--三个晶体管类型相同，才添加此约束
                            if (transistorList.get(i).width > transistorList.get(j).width && transistorList.get(j).width < transistorList.get(k).width) {
//                                System.out.println("这三个同时共用有源区");
                                IloIntExpr expr = cplex.sum(aArr[i][j], aArr[j][k]);
                                cplex.addLe(expr, 1);
                            }
                        }
                    }
                }
            }
        }

        //// 目标函数
        /// 最优化布局宽度得分，[0,40]，算出来超出40分
        IloNumExpr widthScore = cplex.prod(50, cplex.diff(1, cplex.prod(cplex.diff(width, instance.refWidth), 1.0 / (instance.refWidth + 20))));
//        IloNumExpr widthScore = cplex.diff(50, width);
        /// 可布线性（布线复杂度）
        IloNumExpr bbox = cplex.numExpr();
        IloNumExpr[] maxArr = new IloNumExpr[netList.size()];
        IloNumExpr[] minArr = new IloNumExpr[netList.size()];
        for (int n = 0; n < netList.size(); n++) {
            // 遍历每个线网，找到最maxX和minX
            String net = netList.get(n);
            if (net.equals("VDD") || net.equals("VSS")) {
                continue;
            }
            maxArr[n] = cplex.numExpr();
            maxArr[n] = cplex.sum(maxArr[n], -1);
            minArr[n] = cplex.numExpr();
            minArr[n] = cplex.sum(minArr[n], M);
            for (int i = 0; i < transistorList.size(); i++) {
                Transistor transistor = transistorList.get(i);
                if (net.equals(transistor.gate)) {
                    // 更新gate线网的最大、最小x坐标
                    maxArr[n] = cplex.max(maxArr[n], xArr[i]);
                    minArr[n] = cplex.min(minArr[n], xArr[i]);
                }
                if (net.equals(transistor.source)) {
                    IloNumExpr sum = cplex.sum(cplex.sum(xArr[i], fArr[i]), -0.5);
                    maxArr[n] = cplex.max(maxArr[n], sum);
                    minArr[n] = cplex.min(minArr[n], sum);
                }
                if (net.equals(transistor.drain)) {
                    IloNumExpr sum = cplex.sum(cplex.diff(xArr[i], fArr[i]), 0.5);
                    maxArr[n] = cplex.max(maxArr[n], sum);
                    minArr[n] = cplex.min(minArr[n], sum);
                }
            }
            bbox = cplex.sum(bbox, cplex.diff(maxArr[n], minArr[n]));
        }
        IloNumExpr bsScore = cplex.min(30, cplex.prod(30, cplex.diff(1, cplex.prod(cplex.diff(bbox, instance.refWidth * (instance.pinList.size() - 1)), 1.0 / 60))));

        /// 对称性 初始分数为10，一旦有一个x上面没有同时存在 NMOS 和 PMOS ，分数就减去1
        IloNumExpr symmetricScore = cplex.numExpr();
        symmetricScore = cplex.sum(symmetricScore, 20);
        for (int i = 0; i < transistorList.size(); i++) {
            IloLinearIntExpr sum = cplex.linearIntExpr();
            // 通过对bArr[i][j]、bArr[j][i]求和，如果sum==1，说明有其他晶体管和i共用栅极；否则为0，需要扣除一分
            for (int j = 0; j < transistorList.size(); j++) {
                if (i != j) {
                    sum.addTerm(bArr[i][j], 1);
                    sum.addTerm(bArr[j][i], 1);
                }
            }
            symmetricScore = cplex.diff(symmetricScore, cplex.diff(1, sum));
        }

        /// 最大化分数
        IloNumExpr score = cplex.sum(widthScore, symmetricScore, bsScore);
        cplex.addMaximize(score);
//        cplex.addMaximize(widthScore);

        // 设置最大求解时间为60秒
        cplex.setParam(IloCplex.DoubleParam.TiLim, TIME_LIMIT_SECOND);
        cplex.setOut(null);
//        cplex.setParam(IloCplex.IntParam.Threads,1);
//        cplex.exportModel("cplex.lp");
        long start = System.currentTimeMillis();
        if (cplex.solve()) {
//            System.out.println("ref_width：" + instance.refWidth);
//            System.out.println("pin个数:" + instance.pinList.size());
//            System.out.println("总分数：" + cplex.getObjValue());
//            System.out.println("布局宽度得分：" + cplex.getValue(widthScore));
//            System.out.println("bbox：" + cplex.getValue(bbox));
//            System.out.println("可布线性得分：" + cplex.getValue(bsScore));
//            System.out.println("drc得分：" + cplex.getValue(drcScore));
//            System.out.println("对称性得分：" + cplex.getValue(symmetricScore));

            gap = cplex.getMIPRelativeGap();
            bestObjValue = cplex.getBestObjValue();
            currentObjValue = cplex.getObjValue();
            relativeGap = (bestObjValue - currentObjValue) / Math.max(1, Math.abs(bestObjValue));
            System.out.println("bbox：" + cplex.getValue(bbox));
            System.out.println("widthScore：" + cplex.getValue(widthScore));
            System.out.println("bsScore：" + cplex.getValue(bsScore));
            System.out.println("symmetricScore：" + cplex.getValue(symmetricScore));

            if (System.currentTimeMillis() - start > TIME_LIMIT_SECOND * 1000) {
                isBest = false;
            } else {
                isBest = true;
            }

            int usedWid = 0;
            for (int i = 0; i < transistorList.size(); i++) {
                Transistor transistor = transistorList.get(i);
                transistor.x = (int) Math.round(cplex.getValue(xArr[i]));
                usedWid = Math.max(usedWid, transistor.x + 1);
                int f = (int) Math.round(cplex.getValue(fArr[i]));
                if (f == 1) {
                    //--if-- 翻转
                    String temp = transistor.source;
                    transistor.source = transistor.drain;
                    transistor.drain = temp;
                }
            }
        } else {
//            System.out.println("----------------------------------求解失败----------------------------------");
            throw new Exception("求解失败");
        }
        cplex.end();

//        System.out.println("求解时间：" + (System.currentTimeMillis() - start) + "ms");
        return transistorList;
    }


    /**
     * 初始化决策变量
     *
     * @param transistorList
     * @param cplex
     * @param aArr           第i个晶体管和第j个晶体管是否共用有源区 i,j有顺序，有i在前还是j在前的说法
     * @param bArr           第i个晶体管和第j个晶体管是否共用栅极 i,j没有顺序，共用就是共用
     * @param zArr
     * @param qArr
     * @throws IloException
     */
    private void initVariable2(List<Transistor> transistorList, IloCplex cplex, IloIntVar[][] aArr, IloIntVar[][] bArr, IloIntVar[][] zArr, IloIntVar[][] qArr) throws IloException {
        for (int i = 0; i < transistorList.size(); i++) {
//            IloLinearIntExpr expr = cplex.linearIntExpr();
            for (int j = 0; j < transistorList.size(); j++) {
                zArr[i][j] = cplex.boolVar();
                qArr[i][j] = cplex.boolVar();
                if (i == j) {
                    aArr[i][j] = cplex.intVar(0, 0);
                    bArr[i][j] = cplex.intVar(0, 0);
                } else {
                    Transistor transistorI = transistorList.get(i);
                    Transistor transistorJ = transistorList.get(j);
                    // 判断第i个晶体和第j个晶体的源漏是否有相同的可能
                    if (transistorI.source.equals(transistorJ.source) || transistorI.source.equals(transistorJ.drain) ||
                            transistorI.drain.equals(transistorJ.source) || transistorI.drain.equals(transistorJ.drain)) {
                        // --if-- 可能可以共用有源区
                        aArr[i][j] = cplex.boolVar();
                        aArr[j][i] = cplex.boolVar();
                    } else {
                        // --if-- 无法共用有源区
                        aArr[i][j] = cplex.intVar(0, 0);
                        aArr[j][i] = cplex.intVar(0, 0);
                    }

                    if (i < j) {
                        if (transistorI.y == transistorJ.y) {
                            // --if-- 晶体管类型相同，不可能共用栅极
                            bArr[i][j] = cplex.intVar(0, 0);
                        } else if (transistorI.gate.equals(transistorJ.gate)) {
                            //  --if-- 晶体管类型不同，有相同的栅极，可以选择是否共用栅极
                            bArr[i][j] = cplex.boolVar();
                        } else {
                            // --if-- 栅极不同，无法共用栅极
                            bArr[i][j] = cplex.intVar(0, 0);
                        }
                    } else {
                        bArr[i][j] = cplex.intVar(0, 0);
                    }

                }
//                expr.addTerm(bArr[i][j],1);
            }
//            cplex.le(expr,1);
        }
    }

    /**
     * 初始化决策变量
     *
     * @param instance
     * @param transistorList
     * @param netAndCodeMap
     * @param cplex
     * @param fArr
     * @param xArr
     * @param leftArr
     * @param rightArr
     * @throws IloException
     */
    private void initVariable1(Instance instance, List<Transistor> transistorList, Map<String, Integer> netAndCodeMap, IloCplex cplex, IloIntVar width, IloIntVar[] fArr, IloIntVar[] xArr, IloNumExpr[] leftArr, IloNumExpr[] rightArr) throws IloException {
        for (int i = 0; i < transistorList.size(); i++) {
            Transistor transistor = transistorList.get(i);
            // 最大值不超过
            xArr[i] = cplex.intVar(0, Math.max(instance.nMosNum, instance.pMosNum) * 2 - 1);
            cplex.addGe(width, cplex.sum(xArr[i], 1));
            fArr[i] = cplex.boolVar();
            // 根据 是否翻转 设置 晶体管真正的源漏
            leftArr[i] = cplex.sum(cplex.prod(cplex.diff(1, fArr[i]), netAndCodeMap.get(transistor.source)), cplex.prod(fArr[i], netAndCodeMap.get(transistor.drain)));
            rightArr[i] = cplex.sum(cplex.prod(fArr[i], netAndCodeMap.get(transistor.source)), cplex.prod(cplex.diff(1, fArr[i]), netAndCodeMap.get(transistor.drain)));
        }
    }

    /**
     * 给线网设置编码
     *
     * @param transistorList
     * @return
     */
    private Map<String, Integer> codeNet(List<Transistor> transistorList) {
        Map<String, Integer> netAndCodeMap = new HashMap<>();
        int code = 0;
        for (Transistor transistor : transistorList) {

            if (!netAndCodeMap.containsKey(transistor.source)) {
                netAndCodeMap.put(transistor.source, code);
                code++;
            }
            if (!netAndCodeMap.containsKey(transistor.gate)) {
                netAndCodeMap.put(transistor.gate, code);
                code++;
            }
            if (!netAndCodeMap.containsKey(transistor.drain)) {
                netAndCodeMap.put(transistor.drain, code);
                code++;
            }
        }
        return netAndCodeMap;
    }

}
