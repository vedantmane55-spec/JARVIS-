package in.vedyya.ultron;
import java.util.*;
// Log spectral energies from 20 ms of speech, normalized against microphone gain.
final class Phrase {
    static final double[] frequencies={220,340,500,710,950,1250,1620,2050,2600,3300};
    static double[] features(short[] frame){
        double[] bands=new double[frequencies.length];
        double mean=0;
        for(int b=0;b<bands.length;b++){
            double coef=2*Math.cos(2*Math.PI*frequencies[b]/16000),p=0,q=0;
            for(short sample:frame){double next=sample+coef*p-q;q=p;p=next;}
            bands[b]=Math.log1p(Math.max(0,p*p+q*q-coef*p*q));mean+=bands[b];
        }
        mean/=bands.length;double norm=0;
        for(int b=0;b<bands.length;b++){bands[b]-=mean;norm+=bands[b]*bands[b];}
        norm=Math.sqrt(norm)+1e-8;
        for(int b=0;b<bands.length;b++)bands[b]/=norm;
        return bands;
    }
    static boolean matches(List<double[]> a,List<double[]> b){
        if(a.isEmpty()||b.isEmpty()||a.size()>b.size()*1.6||b.size()>a.size()*1.6)return false;
        double[] prev=new double[b.size()+1];Arrays.fill(prev,Double.POSITIVE_INFINITY);prev[0]=0;
        for(double[] frame:a){
            double[] next=new double[prev.length];next[0]=Double.POSITIVE_INFINITY;
            for(int j=1;j<next.length;j++){
                double cost=0;for(int k=0;k<frame.length;k++)cost+=Math.pow(frame[k]-b.get(j-1)[k],2);
                next[j]=cost+Math.min(prev[j-1],Math.min(prev[j],next[j-1]));
            }prev=next;
        }
        return prev[b.size()]/Math.max(a.size(),b.size())<0.59;
    }
}
