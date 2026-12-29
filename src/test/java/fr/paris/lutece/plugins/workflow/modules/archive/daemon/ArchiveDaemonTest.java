/*
 * Copyright (c) 2002-2021, City of Paris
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
package fr.paris.lutece.plugins.workflow.modules.archive.daemon;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.modules.archive.ArchivalType;
import fr.paris.lutece.plugins.workflow.modules.archive.business.ArchiveConfig;
import fr.paris.lutece.plugins.workflow.modules.archive.service.IArchiveService;
import fr.paris.lutece.plugins.workflow.modules.archive.service.TaskArchive;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * The archive daemon handles the resources one by one
 */
public class ArchiveDaemonTest extends LuteceTestCase
{
    private static final int REFUSED = 2;
    private static final int FAILING = 3;

    /**
     * A resource that an archiver cannot process is left as it is, and a failure does not stop the next resources
     */
    @Test
    public void testOneResourceDoesNotStopTheOthers( ) throws ReflectiveOperationException
    {
        List<Integer> listArchived = new ArrayList<>( );
        ArchiveDaemon daemon = new ArchiveDaemon( );
        Field field = ArchiveDaemon.class.getDeclaredField( "_archiveService" );
        field.setAccessible( true );
        field.set( daemon, createService( listArchived ) );
        ArchiveConfig config = new ArchiveConfig( );
        config.setTypeArchival( ArchivalType.DELETE );
        TaskArchive task = new TaskArchive( );
        task.setId( 5 );

        daemon.archiveResources( List.of( resource( 1 ), resource( REFUSED ), resource( FAILING ), resource( 4 ) ), task, config );

        assertEquals( List.of( 1, 4 ), listArchived );
    }

    private static ResourceWorkflow resource( int nId )
    {
        ResourceWorkflow resource = new ResourceWorkflow( );
        resource.setIdResource( nId );
        return resource;
    }

    private static IArchiveService createService( List<Integer> listArchived )
    {
        return (IArchiveService) Proxy.newProxyInstance( ArchiveDaemonTest.class.getClassLoader( ), new Class<?> [ ] { IArchiveService.class },
                ( proxy, method, args ) -> {
                    int nId = ( (ResourceWorkflow) args [0] ).getIdResource( );
                    switch( method.getName( ) )
                    {
                        case "isResourceUpForArchival":
                            return true;
                        case "canArchive":
                            return nId != REFUSED;
                        case "archiveResource":
                            if ( nId == FAILING )
                            {
                                throw new IllegalStateException( "failure of the test" );
                            }
                            listArchived.add( nId );
                            return null;
                        default:
                            throw new UnsupportedOperationException( method.getName( ) );
                    }
                } );
    }
}
