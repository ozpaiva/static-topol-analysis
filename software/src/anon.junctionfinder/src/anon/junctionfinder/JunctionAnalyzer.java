package anon.junctionfinder;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import anon.commons.callgraph.CallGraph;
import anon.commons.callgraph.Method;
import anon.commons.packdepgraph.Package;
import anon.commons.packdepgraph.AppPackage;
import anon.commons.packdepgraph.Dependency;
import anon.commons.packdepgraph.PackDepGraph;
import anon.commons.packgroupdepgraph.PackGroupDepGraph;
import anon.commons.packgroupdepgraph.PackageGroup;
import anon.commons.packgroupdepgraph.SuperDependency;

public class JunctionAnalyzer {
	
	private CallGraph cg;
	private PackDepGraph pdg;
	private PackGroupDepGraph pgdg;
	
	private Method[] mtdsOfInterest;
	private Package[] packsOfInterest;
	private Map<Method,Integer[]> attrMap;
	
	public JunctionAnalyzer(
			CallGraph cg, 
			PackDepGraph pdg, 
			PackGroupDepGraph pgdg) {
		this.cg = cg;
		this.pdg = pdg;
		this.pgdg = pgdg;
	}
	
	public List<Junction> run(Method[] mtdsOfInterest) {
		this.mtdsOfInterest = mtdsOfInterest;
		this.attrMap = new HashMap<Method,Integer[]>();
		this.packsOfInterest = new Package[mtdsOfInterest.length];
		
		for (int i=0; i<mtdsOfInterest.length; i++)
			packsOfInterest[i] = pdg.getPackBySig(mtdsOfInterest[i].getPackageName());
		
		for (Method m : cg.getAllMethods()) {
			Integer[] attrArray = new Integer[mtdsOfInterest.length];
			
			for (int i=0; i<attrArray.length;i++)
				attrArray[i] = Integer.MAX_VALUE;
			
			attrMap.put(m, attrArray);
		}
		
		new AttributeFiller().run();
		
		List<Method> junctions = new ArrayList<Method>();
		
		for (Method m : cg.getApplicationMethods()) {
			if (isComplete(m) && (isJunctionNode(m) || isRejunctionNode(m)))
				junctions.add(m);
		}
		
		List<Junction> junctionDescs = new ArrayList<Junction>();
		
		for (Method junction : junctions)
			junctionDescs.add(new Junction(junction));
		
		return junctionDescs;
	}
	
	private final class AttributeFiller {
		
		private Set<Method> visitedNodes;
		private int index;
		
		public void run() {
			visitedNodes = new HashSet<Method>();
			
			//one dijkstra run per method of interest
			for (int i=0; i<mtdsOfInterest.length; i++) {
				index = i;
				visitedNodes.clear();
				attrMap.get(mtdsOfInterest[i])[i] = 0;
				visitNode(mtdsOfInterest[i]);
			}
		}
		
		private void visitNode(Method m) {
			visitedNodes.add(m);
			
			int d = attrMap.get(m)[index] + 1;
			
			List<Method> callers = cg.getCallerMethodsOfMethod(m);
			
			for (Method neig : callers) {
				if (!visitedNodes.contains(neig)) {
					Integer[] attrs = attrMap.get(neig);
					
					if (attrs[index] > d)
						attrs[index] = d;
				}
			}
			
			for (Method neig : callers)
				if (!visitedNodes.contains(neig))
					visitNode(neig);
		}
	}
	
	private boolean isComplete(Method m) {
		boolean result = true;
		
		Integer[] attrs = attrMap.get(m);
		
		for (int i=0; i<attrs.length; i++)
			if (attrs[i] == Integer.MAX_VALUE)
				result = false;
		
		return result;
	}
	
	private boolean isJunctionNode(Method m) {
		boolean result = true;
		
		List<Method> neigbs = cg.getMethodsCalledByMethod(m);
		
		if (neigbs.size() == 0)
			result = false;
		else
			for (Method n : neigbs)
				if (isComplete(n))
					result = false;
		
		return result;
	}
	
	private boolean isRejunctionNode(Method m) {
		boolean result = true;
		
		boolean[] attrAcc = new boolean[mtdsOfInterest.length]; 
		
		for (Method n : cg.getMethodsCalledByMethod(m)) {
			if (!isComplete(n)) {
				Integer[] attrs2 = attrMap.get(n);
				
				for (int i=0; i<attrAcc.length; i++)
					if (attrs2[i] < Integer.MAX_VALUE)
						attrAcc[i] = true;
			}
		}
		
		for (int i=0; i<attrAcc.length; i++)
			if (!attrAcc[i])
				result = false;
		
		return result;		
	}

	public final class Junction {
		
		private Method m;
		
		//paths of methods, lowest level
		@SuppressWarnings("unchecked")
		private List<Method>[] metdPaths = (List<Method>[])
		Array.newInstance(ArrayList.class, mtdsOfInterest.length);
		
		//paths of classes, middle level
		@SuppressWarnings("unchecked")
		private List<Package>[] packPaths = (List<Package>[])
		Array.newInstance(ArrayList.class, mtdsOfInterest.length);
		
		//paths of clusters, highest level
		@SuppressWarnings("unchecked")
		private List<PackageGroup>[] clstPaths = (List<PackageGroup>[])
		Array.newInstance(ArrayList.class, mtdsOfInterest.length);
		
		/*
		 * Matrices of statistics:
		 * - sizes of paths
		 * - absolute and avg of incidences (number of calls to package 
		 *   containing the method of interest)
		 * - average, deviation, min, max connectivity between methods, clusters
		 *   and packages
		 * - average, deviation, min, max sizes of clusters, packages, methods 
		 *   (in this case: number of total calls from methods in the path, 
		 *   estimating how big is each method)  
		 */
		private Integer[][] pathsSizes    = new Integer[3][mtdsOfInterest.length];
		
		private Integer[][] absIncidences = new Integer[3][mtdsOfInterest.length];
		private Double[][]  relIncidences = new  Double[3][mtdsOfInterest.length];
		
		private Double[][]  avgConnvity   = new  Double[2][mtdsOfInterest.length];
		private Double[][]  devConnvity   = new  Double[2][mtdsOfInterest.length];
		private Double[][]  minConnvity   = new  Double[2][mtdsOfInterest.length];
		private Double[][]  maxConnvity   = new  Double[2][mtdsOfInterest.length];
		
		private Double[][]  avgSize       = new  Double[3][mtdsOfInterest.length];
		private Double[][]  devSize       = new  Double[3][mtdsOfInterest.length];
		private Integer[][] minSize       = new Integer[3][mtdsOfInterest.length];
		private Integer[][] maxSize       = new Integer[3][mtdsOfInterest.length];
		
		private Junction() {}
		
		private Junction(Method m) {
			this.m = m;
			
			for (int i=0; i< mtdsOfInterest.length; i++) {
				this.metdPaths[i] = followPathMethods(m, i);
				this.pathsSizes[0][i] = metdPaths[i].size() - 1; 
				
				this.packPaths[i] = followPathPackages(metdPaths[i]);
				this.pathsSizes[1][i] = packPaths[i].size() - 1;
				
				this.clstPaths[i] = followPathClusters(packPaths[i]);
				this.pathsSizes[2][i] = clstPaths[i].size() - 1;
			}
			
			calculateIncidences();
			calculateConnectivity();
			calculateSizes();
		}
		
		private List<Method> followPathMethods(Method stNode, int index) {
			List<Method> r = new ArrayList<Method>();
			
			Method curr = stNode;
			while (curr != mtdsOfInterest[index]) {
				int d = attrMap.get(curr)[index];
				
				for (Method n : cg.getMethodsCalledByMethod(curr)) {
					int dc = attrMap.get(n)[index];
					
					if (dc < d) {
						r.add(curr);
						curr = n;
						break;
					}
				}
			}
			
			r.add(mtdsOfInterest[index]);
			
			return r;
		}
		
		private List<Package> followPathPackages(List<Method> path) {
			List<Package> result = new ArrayList<Package>();
			
			Package curr = null;
			for (Method mt : path) {
				Package canddt = pdg.getPackBySig(mt.getPackageName());
				
				if (curr == null || !curr.equals(canddt)) {
					curr = canddt;
					result.add(curr);
				}
			}
			
			return result;
		}
		
		private List<PackageGroup> followPathClusters(List<Package> path) {
			List<PackageGroup> result = new ArrayList<PackageGroup>();
			
			PackageGroup curr = null;
			for (Package p : path) {
				PackageGroup canddt = pgdg.getContainingCluster(p);
				
				if (curr == null || !curr.equals(canddt)) {
					curr = canddt;
					result.add(curr);
				}
			}
			
			return result;
		}
		
		private void calculateIncidences() {
			for (int i=0; i<mtdsOfInterest.length; i++) {
				//incidence along the path on the call graph
				int acc;
				absIncidences[0][i] = acc = 0;
				for (Method m : metdPaths[i]) {
					List<Method> calledMethods = cg.getMethodsCalledByMethod(m);
					
					acc += calledMethods.size();
					
					for (Method called : calledMethods)
						if (packsOfInterest[i].getSignature().equals(called.getPackageName()))
							absIncidences[0][i] += 1;
				}
				relIncidences[0][i] = ((double) absIncidences[0][i]) / acc;
				
				//incidence of the last package on the path on the pack of interest
				Package lastp = packPaths[i].get(packPaths[i].size() - 2);			
				absIncidences[1][i] = pdg.getDependencyBetween(
						lastp.id, packsOfInterest[i].id
						).getCallCount();
				acc = 0;
				for (Dependency d : pdg.getDependenciesFrom(lastp.id))
					acc += d.getCallCount();
				relIncidences[1][i] = ((double) absIncidences[1][i]) / acc; 
				
				//incidence of the last package on the cluster on the pack of interest
				PackageGroup lastc = clstPaths[i].get(clstPaths[i].size() - 2);
				absIncidences[2][i] = acc = 0;
				for (Package p : lastc.getPackages()) {
 					Dependency d = pdg.getDependencyBetween(
 							p.id, packsOfInterest[i].id
 					);
					if (d != null)
						absIncidences[2][i] += d.getCallCount();
					
					for (Dependency d2 : pdg.getDependenciesFrom(p.id))
						acc += d2.getCallCount();
				}
				relIncidences[2][i] = ((double) absIncidences[2][i]) / acc;
			}
		}
		
		private void calculateConnectivity() {
			for (int i=0; i<mtdsOfInterest.length; i++) {
				//for the method path
				Double min, max, avgAcc, avgSqAcc;
				min = Double.MAX_VALUE;
				max = avgAcc = avgSqAcc = 0.0;
				for (int j=0; j<packPaths[i].size()-1; j++) {
					Package p1 = packPaths[i].get(j);
					Package p2 = packPaths[i].get(j + 1);
					
					int nom = pdg.getDependencyBetween(p1.id, p2.id).getCallCount();
					int denom = 0;
					for (Dependency d : pdg.getDependenciesFrom(p1.id))
						denom += d.getCallCount();
					
					Double conn = ((double) nom)/denom;
					
					if (conn < min)
						min = conn;
					if (conn > max)
						max = conn;
					
					avgAcc += conn;
					avgSqAcc += (conn * conn);
				}
				Double avg = avgAcc / (packPaths[i].size()-1);
				Double dev = Math.sqrt(
						avgSqAcc / (packPaths[i].size()-1) - avg * avg
				);
				avgConnvity[0][i] = avg;
				devConnvity[0][i] = dev;
				minConnvity[0][i] = min;
				maxConnvity[0][i] = max;
				
				//for the cluster path
				min = Double.MAX_VALUE;
				max = avgAcc = avgSqAcc = 0.0;
				for (int j=0; j<clstPaths[i].size()-1; j++) {
					PackageGroup c1 = clstPaths[i].get(j);
					PackageGroup c2 = clstPaths[i].get(j + 1);
					
					int nom;
					if (c2 != null) {
						 nom = pgdg.getSuperdependencyBetween(c1, c2).
								getCallCount();
					} else {
						nom = absIncidences[2][i];
					}
					int denom = 0;
					for (SuperDependency sd : pgdg.getSuperdependenciesFrom(c1))
						denom += sd.getCallCount();

					Double conn = ((double) nom)/denom;

					if (conn < min)
						min = conn;
					if (conn > max)
						max = conn;

					avgAcc += conn;
					avgSqAcc += (conn * conn);
				}
				avg = avgAcc / (clstPaths[i].size()-1);
				dev = Math.sqrt(
						avgSqAcc / (clstPaths[i].size()-1) - avg * avg
				);
				avgConnvity[1][i] = avg;
				devConnvity[1][i] = dev;
				minConnvity[1][i] = min;
				maxConnvity[1][i] = max;				
			}
		}
		
		private void calculateSizes() {
			for (int i=0; i<mtdsOfInterest.length; i++) {
				//for the method path
				Double avgAcc, avgSqAcc;
				Integer min, max;
				min = Integer.MAX_VALUE;
				max = 0;
				avgAcc = avgSqAcc = 0.0;
				for (int j=0; j < metdPaths[i].size()-1; j++) { 
					Method m = metdPaths[i].get(j);
					
					int totalCalled = cg.getMethodsCalledByMethod(m).size();

					avgAcc += totalCalled;
					avgSqAcc += (totalCalled * totalCalled);

					if (totalCalled < min)
						min = totalCalled;
					if (totalCalled > max)
						max = totalCalled;
				}
				Double avg = ((double) avgAcc) / (metdPaths[i].size() - 1);
				Double dev = Math.sqrt(avgSqAcc / (metdPaths[i].size() - 1) - avg * avg);
				avgSize[0][i] = avg;
				devSize[0][i] = dev;
				minSize[0][i] = min;
				maxSize[0][i] = max;
				
				//for the package path
				min = Integer.MAX_VALUE;
				max = 0;
				avgAcc = avgSqAcc = 0.0;
				for (Package p : packPaths[i]) {
					if (p instanceof AppPackage) {
						int totalMethods = p.getMethods().size();

						avgAcc += totalMethods;
						avgSqAcc += (totalMethods * totalMethods);
						
						if (totalMethods < min)
							min = totalMethods;
						if (totalMethods > max)
							max = totalMethods;
					}
				}
				avg = ((double) avgAcc) / (packPaths[i].size() - 1);
				dev = Math.sqrt(avgSqAcc / (packPaths[i].size() - 1) - avg * avg);
				avgSize[1][i] = avg;
				devSize[1][i] = dev;
				minSize[1][i] = min;
				maxSize[1][i] = max;
				
				//for the cluster path
				min = Integer.MAX_VALUE;
				max = 0;
				avgAcc = avgSqAcc = 0.0;
				for (PackageGroup c : clstPaths[i]) {
					if (c != null) {
						int totalMethods = 0;
						for (Package p : c.getPackages())
							totalMethods += p.getMethods().size();

						avgAcc += totalMethods;
						avgSqAcc += (totalMethods * totalMethods);
						
						if (totalMethods < min)
							min = totalMethods;
						if (totalMethods > max)
							max = totalMethods;
					}
				}
				avg = ((double) avgAcc) / (clstPaths[i].size() - 1);
				dev = Math.sqrt(avgSqAcc / (clstPaths[i].size() - 1) - avg * avg);
				avgSize[2][i] = avg;
				devSize[2][i] = dev;
				minSize[2][i] = min;
				maxSize[2][i] = max;
			}
		}
		
		public Method getMethod() {
			return m;
		}
		
		public Integer[][] getPathsSizes() {
			return pathsSizes;
		}
		
		public List<PackageGroup>[] getClusterPaths() {
			return clstPaths;
		}
		
		public List<Package>[] getPackagePaths() {
			return packPaths;
		}
		
		public List<Method>[] getMethodPaths() {
			return metdPaths;
		}
		
		public Integer[][] getAbsoluteIncidences() {
			return absIncidences;
		}
		
		public Double[][] getRelativeIncidences() {
			return relIncidences;
		}
		
		public Double[][][] getConnectivityStatistics() {
			return new Double[][][] {
				avgConnvity, devConnvity, minConnvity, maxConnvity
			};
		}
		
		public Object[][][] getSizesStatistics() {
			return new Object[][][] {
				avgSize, devSize, minSize, maxSize
			};
		}
	}
}
