/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.web.task;

import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

import fr.paris.lutece.portal.web.upload.MultipartHttpServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

/**
 * The request given to the task components to save the configuration of a task: without the parameter naming the identifier of the
 * configuration (idTask). The components populate the configuration they loaded for the task checked by the workflow screens; a parameter
 * idTask would make them write the configuration of another task, of a workflow of another workgroup.
 */
final class TaskConfigRequest extends HttpServletRequestWrapper
{
    static final String PROPERTY_ID_TASK = "idTask";

    private final Map<String, String [ ]> _mapParameters;

    private TaskConfigRequest( HttpServletRequest request, Map<String, String [ ]> mapParameters )
    {
        super( request );
        _mapParameters = mapParameters;
    }

    /**
     * Gives the request without the parameter idTask; a multipart request stays a multipart request (with its files)
     *
     * @param request
     *            the request of the screen
     * @return the request given to the task component
     */
    static HttpServletRequest of( HttpServletRequest request )
    {
        Map<String, String [ ]> mapParameters = new LinkedHashMap<>( );

        for ( Map.Entry<String, String [ ]> entry : request.getParameterMap( ).entrySet( ) )
        {
            if ( !isIdTask( entry.getKey( ) ) )
            {
                mapParameters.put( entry.getKey( ), entry.getValue( ) );
            }
        }

        if ( request instanceof MultipartHttpServletRequest multipartRequest )
        {
            return new MultipartHttpServletRequest( request, multipartRequest.getFileListMap( ), mapParameters );
        }

        return new TaskConfigRequest( request, Collections.unmodifiableMap( mapParameters ) );
    }

    /**
     * Tells whether a parameter names the property idTask, also indexed, mapped or nested (idTask[0], idTask(x), idTask.y)
     *
     * @param strName
     *            the name of the parameter
     * @return true if it names idTask
     */
    static boolean isIdTask( String strName )
    {
        int nEnd = strName.length( );

        for ( char c : new char [ ] { '[', '(', '.' } )
        {
            int nIndex = strName.indexOf( c );

            if ( nIndex >= 0 && nIndex < nEnd )
            {
                nEnd = nIndex;
            }
        }

        return PROPERTY_ID_TASK.equalsIgnoreCase( strName.substring( 0, nEnd ).trim( ) );
    }

    @Override
    public Map<String, String [ ]> getParameterMap( )
    {
        return _mapParameters;
    }

    @Override
    public String getParameter( String strName )
    {
        String [ ] values = _mapParameters.get( strName );

        return ( values == null || values.length == 0 ) ? null : values [0];
    }

    @Override
    public String [ ] getParameterValues( String strName )
    {
        return _mapParameters.get( strName );
    }

    @Override
    public Enumeration<String> getParameterNames( )
    {
        return Collections.enumeration( _mapParameters.keySet( ) );
    }
}
