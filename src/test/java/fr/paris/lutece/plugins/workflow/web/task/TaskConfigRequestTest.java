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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.beanutils.BeanUtils;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflowcore.business.config.TaskConfig;
import fr.paris.lutece.portal.service.upload.MultipartItem;
import fr.paris.lutece.portal.web.upload.MultipartHttpServletRequest;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import jakarta.servlet.http.HttpServletRequest;

/**
 * The configuration of a task is saved for this task only: the parameter idTask never reaches the task components (L02-1)
 */
public class TaskConfigRequestTest
{
    /**
     * A configuration
     */
    public static class Config extends TaskConfig
    {
        private String _strMessage;

        public String getMessage( )
        {
            return _strMessage;
        }

        public void setMessage( String strMessage )
        {
            _strMessage = strMessage;
        }
    }

    @Test
    public void testIdTaskIsNotPopulated( ) throws Exception
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.addParameter( "id_task", "10" );
        request.addParameter( "idTask", "20" );
        request.addParameter( "IdTask", "21" );
        request.addParameter( "idTask[0]", "22" );
        request.addParameter( "idTask(x)", "23" );
        request.addParameter( "message", "hello" );
        Config config = new Config( );
        config.setIdTask( 10 );

        HttpServletRequest filtered = TaskConfigRequest.of( request );
        BeanUtils.populate( config, filtered.getParameterMap( ) );

        assertEquals( 10, config.getIdTask( ) );
        assertEquals( "hello", config.getMessage( ) );
        assertNull( filtered.getParameter( "idTask" ) );
        assertEquals( "10", filtered.getParameter( "id_task" ) );
        assertFalse( java.util.Collections.list( filtered.getParameterNames( ) ).contains( "idTask" ) );
    }

    @Test
    public void testMultipartStaysMultipart( )
    {
        Map<String, String [ ]> mapParameters = new HashMap<>( );
        mapParameters.put( "idTask", new String [ ] { "20" } );
        mapParameters.put( "message", new String [ ] { "hello" } );
        Map<String, List<MultipartItem>> mapFiles = new HashMap<>( );
        MultipartHttpServletRequest multipart = new MultipartHttpServletRequest( new MockHttpServletRequest( ), mapFiles, mapParameters );

        HttpServletRequest filtered = TaskConfigRequest.of( multipart );

        assertTrue( filtered instanceof MultipartHttpServletRequest );
        assertNull( filtered.getParameter( "idTask" ) );
        assertEquals( "hello", filtered.getParameter( "message" ) );
    }
}
