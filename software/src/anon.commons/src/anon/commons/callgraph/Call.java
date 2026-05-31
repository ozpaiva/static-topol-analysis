package anon.commons.callgraph;

import anon.commons.digraph.Edge;

/**
 * 
 */
public class Call extends Edge<Method> {
	
	/**
	 * 
	 * @param src
	 * @param tgt
	 */
	public Call(Method src, Method tgt) {
		super(src, tgt);
	}

	@Override
	public String toString() {
		return "Call [src=" + src + ", tgt=" + tgt + "]";
	}
	
}
