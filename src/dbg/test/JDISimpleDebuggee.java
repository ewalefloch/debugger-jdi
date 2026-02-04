package dbg.test;

public class JDISimpleDebuggee {

    public static void main(String[] args) {
        String description = "Simple power printer";
        System.out.println(description + " -- starting");
        int x = 40;
        x = x*2;
        int power = 2;
        printPower(x, power);

        Multi m = new Multi();
        int a = m.makeMulti(2,2);
        printPower(a,power);
    }

    public static double power(int x, int power) {
        double powerX = Math.pow(x, power);
        return powerX;
    }

    public static void printPower(int x, int power) {
        double powerX = power(x, power);
        System.out.println(powerX);

        System.out.println("Somme :" + new Somme(5,10).makeSome());
    }
}